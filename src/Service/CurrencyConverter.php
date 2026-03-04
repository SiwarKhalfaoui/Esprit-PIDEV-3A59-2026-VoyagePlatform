<?php

namespace App\Service;

use Psr\Log\LoggerInterface;
use Symfony\Contracts\HttpClient\HttpClientInterface;

class CurrencyConverter
{
    public function __construct(
        private HttpClientInterface $http,
        private LoggerInterface $logger
    ) {}

    /**
     * Convert amount from $from to $to using multiple fallbacks.
     * 1) exchangerate.host /convert
     * 2) exchangerate.host /latest (compute)
     * 3) open.er-api.com (compute)
     * 4) static approx rate table
     */
    public function convert(float $amount, string $from = 'TND', string $to = 'EUR'): ?float
    {
        $from = strtoupper($from);
        $to   = strtoupper($to);

        if ($from === $to) {
            return $amount;
        }

        // 1) Direct convert endpoint
        $result = $this->convertViaExchangerateHostConvert($amount, $from, $to);
        if ($result !== null) {
            return $result;
        }

        // 2) /latest endpoint (same provider)
        $rate = $this->rateViaExchangerateHostLatest($from, $to);
        if ($rate !== null) {
            return round($amount * $rate, 4);
        }

        // 3) Alternate provider (Open ER API)
        $rate = $this->rateViaOpenERApi($from, $to);
        if ($rate !== null) {
            return round($amount * $rate, 4);
        }

        // 4) Static fallback
        $rate = $this->staticApproxRate($from, $to);
        if ($rate !== null) {
            $this->logger->warning('CurrencyConverter: using static fallback rate', [
                'from' => $from, 'to' => $to, 'rate' => $rate,
            ]);
            return round($amount * $rate, 4);
        }

        $this->logger->error('CurrencyConverter: unable to get any rate', [
            'from' => $from, 'to' => $to, 'amount' => $amount,
        ]);
        return null;
    }

    private function convertViaExchangerateHostConvert(float $amount, string $from, string $to): ?float
    {
        $url = sprintf('https://api.exchangerate.host/convert?from=%s&to=%s&amount=%s',
            urlencode($from), urlencode($to), $amount
        );
        try {
            $resp = $this->http->request('GET', $url, [
                'timeout' => 6.0,
                // Uncomment the next line ONLY if you have local SSL CA issues in dev
                // 'verify_peer' => false,
            ]);
            $status = $resp->getStatusCode();
            $data   = $resp->toArray(false);

            if ($status !== 200) {
                $this->logger->warning('exchangerate.host /convert non-200', [
                    'status' => $status, 'body' => $resp->getContent(false),
                ]);
                return null;
            }

            if (!isset($data['result'])) {
                $this->logger->warning('exchangerate.host /convert missing result', ['data' => $data]);
                return null;
            }

            // Expected numeric
            return is_numeric($data['result']) ? (float) $data['result'] : null;
        } catch (\Throwable $e) {
            $this->logger->error('exchangerate.host /convert exception', ['error' => $e->getMessage()]);
            return null;
        }
    }

    private function rateViaExchangerateHostLatest(string $from, string $to): ?float
    {
        $url = sprintf('https://api.exchangerate.host/latest?base=%s&symbols=%s',
            urlencode($from), urlencode($to)
        );
        try {
            $resp = $this->http->request('GET', $url, [
                'timeout' => 6.0,
                // 'verify_peer' => false, // only if you face local SSL CA issues
            ]);
            $status = $resp->getStatusCode();
            $data   = $resp->toArray(false);

            if ($status !== 200) {
                $this->logger->warning('exchangerate.host /latest non-200', [
                    'status' => $status, 'body' => $resp->getContent(false),
                ]);
                return null;
            }

            if (!isset($data['rates'][$to])) {
                $this->logger->warning('exchangerate.host /latest missing rate', ['data' => $data]);
                return null;
            }

            return is_numeric($data['rates'][$to]) ? (float) $data['rates'][$to] : null;
        } catch (\Throwable $e) {
            $this->logger->error('exchangerate.host /latest exception', ['error' => $e->getMessage()]);
            return null;
        }
    }

    private function rateViaOpenERApi(string $from, string $to): ?float
    {
        // Open ER API: https://open.er-api.com/v6/latest/TND
        // It returns a JSON with "rates": { "EUR": x.xx, ... }
        $url = sprintf('https://open.er-api.com/v6/latest/%s', urlencode($from));
        try {
            $resp = $this->http->request('GET', $url, ['timeout' => 6.0]);
            $status = $resp->getStatusCode();
            $data   = $resp->toArray(false);

            if ($status !== 200 || ($data['result'] ?? '') !== 'success') {
                $this->logger->warning('open.er-api.com non-success', [
                    'status' => $status, 'data' => $data,
                ]);
                return null;
            }

            if (!isset($data['rates'][$to])) {
                $this->logger->warning('open.er-api.com missing rate', ['data' => $data]);
                return null;
            }

            return is_numeric($data['rates'][$to]) ? (float) $data['rates'][$to] : null;
        } catch (\Throwable $e) {
            $this->logger->error('open.er-api.com exception', ['error' => $e->getMessage()]);
            return null;
        }
    }

    private function staticApproxRate(string $from, string $to): ?float
    {
        // You can adjust these approximate rates if you work offline frequently.
        $approx = [
            'TND' => [
                'EUR' => 0.29,
                'USD' => 0.32,
                'GBP' => 0.25,
                'CAD' => 0.43,
                'SAR' => 1.21,
            ],
            'EUR' => ['TND' => 3.45],
            'USD' => ['TND' => 3.10],
        ];

        return $approx[$from][$to] ?? null;
    }
}