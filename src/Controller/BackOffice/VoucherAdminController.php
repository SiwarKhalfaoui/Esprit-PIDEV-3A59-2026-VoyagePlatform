<?php

namespace App\Controller\BackOffice;

use App\Entity\VoucherCode;
use App\Form\VoucherCodeType;
use App\Repository\VoucherCodeRepository;
use Doctrine\ORM\EntityManagerInterface;
use Knp\Component\Pager\PaginatorInterface;
use Symfony\Bundle\FrameworkBundle\Controller\AbstractController;
use Symfony\Component\HttpFoundation\Request;
use Symfony\Component\HttpFoundation\Response;
use Symfony\Component\Routing\Attribute\Route;

#[Route('/admin/vouchers')]
class VoucherAdminController extends AbstractController
{
    #[Route('/', name: 'admin_vouchers_index', methods: ['GET', 'POST'])]
    public function index(
        Request $request,
        VoucherCodeRepository $voucherRepo,
        EntityManagerInterface $em,
        PaginatorInterface $paginator
    ): Response {
        // New voucher form
        $voucher = new VoucherCode();
        $form    = $this->createForm(VoucherCodeType::class, $voucher);
        $form->handleRequest($request);

        if ($form->isSubmitted() && $form->isValid()) {
            $code = strtoupper(trim($voucher->getCode()));

            // Auto-generate if user typed AUTO
            if ($code === 'AUTO') {
                $code = 'TRAVA-' . strtoupper(bin2hex(random_bytes(3)));
                $voucher->setCode($code);
            }

            $existing = $voucherRepo->findOneBy(['code' => $code]);
            if ($existing) {
                $this->addFlash('danger', 'A voucher with code "' . $code . '" already exists.');
            } else {
                $em->persist($voucher);
                $em->flush();
                $this->addFlash('success', 'Voucher "' . $code . '" created successfully.');
                return $this->redirectToRoute('admin_vouchers_index');
            }
        }

        // Filters
        $q      = $request->query->get('q', '');
        $status = $request->query->get('status', '');
        $order  = $request->query->get('order', 'newest');

        $qb = $voucherRepo->createQueryBuilder('v');

        if ($q) {
            $qb->andWhere('v.code LIKE :q')->setParameter('q', '%' . $q . '%');
        }
        if ($status) {
            $qb->andWhere('v.status = :status')->setParameter('status', $status);
        }

        match ($order) {
            'oldest'     => $qb->orderBy('v.createdAt', 'ASC'),
            'value_asc'  => $qb->orderBy('v.value', 'ASC'),
            'value_desc' => $qb->orderBy('v.value', 'DESC'),
            default      => $qb->orderBy('v.createdAt', 'DESC'),
        };

        $pagination = $paginator->paginate(
            $qb->getQuery(),
            $request->query->getInt('page', 1),
            15
        );

        return $this->render('back_office/vouchers/index.html.twig', [
            'form'       => $form->createView(),
            'pagination' => $pagination,
            'q'          => $q,
            'status'     => $status,
            'order'      => $order,
        ]);
    }

    #[Route('/delete/{id}', name: 'admin_vouchers_delete', methods: ['POST'])]
    public function delete(
        int $id,
        VoucherCodeRepository $voucherRepo,
        EntityManagerInterface $em,
        Request $request
    ): Response {
        $voucher = $voucherRepo->find($id);

        if ($voucher) {
            if ($this->isCsrfTokenValid('delete_voucher_' . $id, $request->request->get('_token'))) {
                $em->remove($voucher);
                $em->flush();
                $this->addFlash('success', 'Voucher deleted.');
            } else {
                $this->addFlash('danger', 'Invalid CSRF token.');
            }
        }

        return $this->redirectToRoute('admin_vouchers_index');
    }
}