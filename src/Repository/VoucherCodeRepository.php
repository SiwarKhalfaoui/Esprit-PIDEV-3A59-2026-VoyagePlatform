<?php

namespace App\Repository;

use App\Entity\VoucherCode;
use Doctrine\Bundle\DoctrineBundle\Repository\ServiceEntityRepository;
use Doctrine\Persistence\ManagerRegistry;

/**
 * @extends ServiceEntityRepository<VoucherCode>
 */
class VoucherCodeRepository extends ServiceEntityRepository
{
    public function __construct(ManagerRegistry $registry)
    {
        parent::__construct($registry, VoucherCode::class);
    }

    /**
     * Find valid (active & not expired) voucher by code
     */
    public function findValidByCode(string $code): ?VoucherCode
    {
        $voucher = $this->findOneBy(['code' => strtoupper($code)]);
        
        if ($voucher && $voucher->isValid()) {
            return $voucher;
        }
        
        return null;
    }

    /**
     * Generate a random voucher code
     */
    public function generateCode(int $length = 8): string
    {
        return strtoupper(bin2hex(random_bytes($length / 2)));
    }
}