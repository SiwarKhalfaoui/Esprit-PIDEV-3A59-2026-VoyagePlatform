<?php

namespace App\Controller;

use App\Service\CurrencyConverter;
use Symfony\Bundle\FrameworkBundle\Controller\AbstractController;
use Symfony\Component\HttpFoundation\JsonResponse;
use Symfony\Component\HttpFoundation\Request;
use Symfony\Component\Routing\Attribute\Route;

#[Route('/api')]
class CurrencyController extends AbstractController
{
    #[Route('/convert', name: 'api_convert_currency', methods: ['GET'])]
    public function convert(Request $request, CurrencyConverter $converter): JsonResponse
    {
        $amount = (float) $request->query->get('amount', 0);
        $from   = strtoupper((string) $request->query->get('from', 'TND'));
        $to     = strtoupper((string) $request->query->get('to', 'EUR'));

        $result = $converter->convert($amount, $from, $to);

        return $this->json([
            'ok'     => $result !== null,
            'amount' => $amount,
            'from'   => $from,
            'to'     => $to,
            'result' => $result,
        ]);
    }
}