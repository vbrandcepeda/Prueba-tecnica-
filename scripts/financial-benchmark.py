"""Run a bounded HTTP benchmark against the local Trinity Compose stack."""

import argparse
import concurrent.futures
import http.cookiejar
import json
import math
import os
import re
import subprocess
import threading
import time
import urllib.error
import urllib.parse
import urllib.request
import uuid
from decimal import Decimal


class Api:
    def __init__(self, base_url):
        self.base_url = base_url.rstrip("/")
        self.csrf_token = None
        cookies = http.cookiejar.CookieJar()
        self.opener = urllib.request.build_opener(urllib.request.HTTPCookieProcessor(cookies))

    def request(self, method, path, payload=None):
        data = None if payload is None else json.dumps(payload).encode("utf-8")
        headers = {"Content-Type": "application/json"}
        if method.upper() not in ("GET", "HEAD", "OPTIONS", "TRACE") and self.csrf_token:
            headers["X-XSRF-TOKEN"] = self.csrf_token
        request = urllib.request.Request(
            self.base_url + path,
            data=data,
            headers=headers,
            method=method,
        )
        started = time.perf_counter()
        try:
            with self.opener.open(request, timeout=60) as response:
                body = response.read().decode("utf-8")
                status = response.status
        except urllib.error.HTTPError as error:
            body = error.read().decode("utf-8", errors="replace")
            status = error.code
        except (urllib.error.URLError, TimeoutError, OSError) as error:
            return 0, (time.perf_counter() - started) * 1000, "", str(error)
        return status, (time.perf_counter() - started) * 1000, body, None

    def authenticate(self, username, password):
        status, _, body, error = self.request("GET", "/api/auth/csrf")
        if error or status != 200:
            raise RuntimeError(f"Unable to obtain CSRF token: {error or body}")
        self.csrf_token = json.loads(body)["token"]
        status, _, body, error = self.request(
            "POST", "/api/auth/login", {"username": username, "password": password}
        )
        if error or status != 204:
            raise RuntimeError(f"Operator login failed: HTTP {status}: {error or body}")
        self.csrf_token = None
        status, _, body, error = self.request("GET", "/api/auth/csrf")
        if error or status != 200:
            raise RuntimeError(f"Unable to refresh CSRF token: {error or body}")
        self.csrf_token = json.loads(body)["token"]

    def require(self, method, path, payload=None, expected=(200,)):
        status, _, body, error = self.request(method, path, payload)
        if error or status not in expected:
            raise RuntimeError(f"{method} {path} returned {status}: {error or body}")
        return json.loads(body) if body else None


class ResourceSampler:
    def __init__(self):
        self.stop_event = threading.Event()
        self.values = {}
        self.errors = []
        self.thread = threading.Thread(target=self.sample, daemon=True)

    def start(self):
        self.thread.start()

    def stop(self):
        self.stop_event.set()
        self.thread.join()
        return {"containers": self.values, "sampling_errors": self.errors}

    def sample(self):
        while not self.stop_event.is_set():
            try:
                output = subprocess.run(
                    [
                        "docker",
                        "stats",
                        "--no-stream",
                        "--format",
                        "{{.Name}}\t{{.CPUPerc}}\t{{.MemUsage}}",
                    ],
                    check=True,
                    capture_output=True,
                    text=True,
                    timeout=10,
                ).stdout
                for line in output.splitlines():
                    name, cpu, memory = line.split("\t", 2)
                    if not name.startswith("prueba-tecnica--"):
                        continue
                    metrics = self.values.setdefault(name, {"peak_cpu_percent": 0.0, "peak_memory_mib": 0.0})
                    metrics["peak_cpu_percent"] = max(metrics["peak_cpu_percent"], float(cpu.rstrip("%")))
                    metrics["peak_memory_mib"] = max(
                        metrics["peak_memory_mib"], memory_mib(memory.split("/", 1)[0].strip())
                    )
            except (OSError, subprocess.SubprocessError, ValueError) as error:
                self.errors.append(str(error))
            self.stop_event.wait(1)


def memory_mib(value):
    match = re.fullmatch(r"([\d.]+)\s*(B|KiB|MiB|GiB)", value)
    if not match:
        raise ValueError(f"Unrecognized Docker memory value: {value}")
    amount = float(match.group(1))
    unit = match.group(2)
    if unit == "GiB":
        return amount * 1024
    if unit == "KiB":
        return amount / 1024
    if unit == "B":
        return amount / (1024 * 1024)
    return amount


def percentile(values, percentile_value):
    ordered = sorted(values)
    index = max(0, math.ceil(percentile_value * len(ordered)) - 1)
    return round(ordered[index], 2)


def create_customer(api, run_id, suffix):
    identification = str(uuid.uuid4().int % 1_000_000_000)
    customer = api.require(
        "POST",
        "/api/v1/customers",
        {
            "identificationType": "CC",
            "identificationNumber": identification,
            "firstNames": "Synthetic Performance",
            "lastName": "Benchmark",
            "email": f"perf-{run_id}-{suffix}@example.test",
            "birthDate": "1990-01-01",
        },
        expected=(201,),
    )
    return customer["id"]


def create_account(api, customer_id):
    account = api.require(
        "POST",
        "/api/v1/accounts",
        {"customerId": customer_id, "type": "SAVINGS", "gmfExempt": False},
        expected=(201,),
    )
    return account["id"]


def run_load(api, name, workers, iterations, request_for):
    start_barrier = threading.Barrier(workers)

    def worker(worker_id):
        results = []
        start_barrier.wait()
        for iteration in range(iterations):
            results.append(request_for(workers, worker_id, iteration))
        return results

    started = time.perf_counter()
    with concurrent.futures.ThreadPoolExecutor(max_workers=workers) as executor:
        batches = list(executor.map(worker, range(workers)))
    elapsed = time.perf_counter() - started
    results = [result for batch in batches for result in batch]
    latencies = [result[1] for result in results]
    errors = [result for result in results if result[0] != 200]
    error_status_counts = {}
    for result in errors:
        key = str(result[0])
        error_status_counts[key] = error_status_counts.get(key, 0) + 1
    return {
        "scenario": name,
        "concurrency": workers,
        "completed": len(results),
        "successes": len(results) - len(errors),
        "errors": len(errors),
        "elapsed_seconds": round(elapsed, 3),
        "throughput_requests_per_second": round(len(results) / elapsed, 2),
        "p50_ms": percentile(latencies, 0.50),
        "p95_ms": percentile(latencies, 0.95),
        "p99_ms": percentile(latencies, 0.99),
        "error_status_counts": error_status_counts,
    }, results


def fetch_balance(api, account_id):
    account = api.require("GET", f"/api/v1/accounts/{account_id}")
    balance = Decimal(account["balance"])
    available = Decimal(account["availableBalance"])
    if balance != available:
        raise RuntimeError(f"Available balance differs from balance for account {account_id}")
    return balance


def verify_balances(api, account_ids, expected_total):
    balances = [fetch_balance(api, account_id) for account_id in account_ids]
    statements = [
        api.require(
            "GET",
            f"/api/v1/transactions/accounts/{account_id}/statement?"
            + urllib.parse.urlencode({"from": "2000-01-01T00:00:00", "to": "2099-12-31T23:59:59"}),
        )
        for account_id in account_ids
    ]
    statement_balances = [Decimal(statement["closingBalance"]) for statement in statements]
    if balances != statement_balances:
        raise RuntimeError(f"Statement/account balances diverged: {balances} != {statement_balances}")
    actual_total = sum(balances, Decimal("0.00"))
    if actual_total != expected_total:
        raise RuntimeError(
            f"Balance invariant failed: expected {expected_total}, got {actual_total}; "
            f"account balances={balances}, statement balances={statement_balances}"
        )
    return balances


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--base-url", default="http://127.0.0.1:8088")
    parser.add_argument("--workers", nargs="+", type=int, default=[1, 10, 25, 50])
    parser.add_argument("--iterations", type=int, default=5)
    parser.add_argument(
        "--confirm-disposable-database",
        action="store_true",
        help="confirm that the target uses a disposable, isolated database",
    )
    args = parser.parse_args()
    if args.iterations < 1 or any(worker < 1 or worker > 50 for worker in args.workers):
        parser.error("iterations must be positive and concurrency must be between 1 and 50")
    if not args.confirm_disposable_database:
        parser.error("benchmark writes financial data; use only with a disposable DB and pass "
                     "--confirm-disposable-database")
    username = os.environ.get("TRINITY_OPERATOR_USERNAME")
    password = os.environ.get("TRINITY_OPERATOR_PASSWORD")
    if not username or not password:
        parser.error("TRINITY_OPERATOR_USERNAME and TRINITY_OPERATOR_PASSWORD must be set")

    api = Api(args.base_url)
    api.authenticate(username, password)
    run_id = uuid.uuid4().hex
    sampler = ResourceSampler()
    results = []
    report = None
    try:
        source_customer = create_customer(api, run_id, "source")
        target_customer = create_customer(api, run_id, "target")
        source = create_account(api, source_customer)
        target = create_account(api, target_customer)
        api.require(
            "POST",
            "/api/v1/transactions/deposits",
            {"accountId": source, "amount": 1_000_000, "idempotencyKey": f"perf-{run_id}-seed"},
        )
        expected_total = Decimal("1000000.00")
        sampler.start()

        scenarios = {
            "customer-search": lambda concurrency, worker, iteration: api.request(
                "GET",
                "/api/v1/customers/search?"
                + urllib.parse.urlencode({"query": "Synthetic", "page": 0, "size": 20}),
            ),
            "accounts-list": lambda concurrency, worker, iteration: api.request("GET", "/api/v1/accounts"),
            "transaction-list": lambda concurrency, worker, iteration: api.request("GET", "/api/v1/transactions"),
            "statement-period": lambda concurrency, worker, iteration: api.request(
                "GET",
                f"/api/v1/transactions/accounts/{source}/statement?"
                + urllib.parse.urlencode({"from": "2000-01-01T00:00:00", "to": "2099-12-31T23:59:59"}),
            ),
            "deposit": lambda concurrency, worker, iteration: api.request(
                "POST",
                "/api/v1/transactions/deposits",
                {
                    "accountId": source,
                    "amount": 1,
                    "idempotencyKey": f"perf-{run_id}-deposit-{concurrency}-{worker}-{iteration}",
                },
            ),
            "withdrawal": lambda concurrency, worker, iteration: api.request(
                "POST",
                "/api/v1/transactions/withdrawals",
                {
                    "accountId": source,
                    "amount": 1,
                    "idempotencyKey": f"perf-{run_id}-withdrawal-{concurrency}-{worker}-{iteration}",
                },
            ),
            "transfer": lambda concurrency, worker, iteration: api.request(
                "POST",
                "/api/v1/transactions/transfers",
                {
                    "sourceAccountId": source,
                    "destinationAccountId": target,
                    "amount": 1,
                    "idempotencyKey": f"perf-{run_id}-transfer-{concurrency}-{worker}-{iteration}",
                },
            ),
        }

        deposit_successes = 0
        withdrawal_successes = 0
        for workers in args.workers:
            for name, request_for in scenarios.items():
                summary, responses = run_load(api, name, workers, args.iterations, request_for)
                if name == "deposit":
                    deposit_successes += summary["successes"]
                    expected_total += Decimal(summary["successes"])
                elif name == "withdrawal":
                    withdrawal_successes += summary["successes"]
                    expected_total -= Decimal(summary["successes"])
                try:
                    summary["balances_after_scenario"] = [
                        str(value) for value in verify_balances(api, [source, target], expected_total)
                    ]
                except RuntimeError as error:
                    successful_operations = [
                        json.loads(result[2])
                        for result in responses
                        if result[0] == 200 and result[2].startswith("{")
                    ]
                    operation_ids = [operation.get("id") for operation in successful_operations]
                    response_amounts = [operation.get("amount") for operation in successful_operations]
                    raise RuntimeError(
                        f"{name} at concurrency={workers}, iterations={args.iterations}: {error}; "
                        f"successful response IDs={operation_ids}, amounts={response_amounts}"
                    ) from error
                summary["completed_http_statuses"] = sorted({result[0] for result in responses})
                results.append(summary)
        resources = sampler.stop()
        sampler = None
        report = {
            "run_id": run_id,
            "base_url": args.base_url,
            "iterations_per_worker": args.iterations,
            "workers": args.workers,
            "invariants": {
                "deposit_successes": deposit_successes,
                "withdrawal_successes": withdrawal_successes,
                "final_total": str(expected_total),
                "available_matches_ledger_balance": True,
                "statement_closing_matches_account_balance": True,
            },
            "docker_resource_peaks": resources,
            "results": results,
        }
    finally:
        if sampler is not None and sampler.thread.is_alive():
            sampler.stop()
    report["synthetic_data_cleanup"] = "not_performed"
    print(json.dumps(report, indent=2))


if __name__ == "__main__":
    main()
