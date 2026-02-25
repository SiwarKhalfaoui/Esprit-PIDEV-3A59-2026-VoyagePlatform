<?php

namespace App\Form;

use App\Entity\VoucherCode;
use Symfony\Component\Form\AbstractType;
use Symfony\Component\Form\Extension\Core\Type\DateType;
use Symfony\Component\Form\Extension\Core\Type\NumberType;
use Symfony\Component\Form\Extension\Core\Type\TextType;
use Symfony\Component\Form\FormBuilderInterface;
use Symfony\Component\OptionsResolver\OptionsResolver;
use Symfony\Component\Validator\Constraints\NotBlank;
use Symfony\Component\Validator\Constraints\Positive;

class VoucherCodeType extends AbstractType
{
    public function buildForm(FormBuilderInterface $builder, array $options): void
    {
        $builder
            ->add('code', TextType::class, [
                'label'       => 'Voucher Code',
                'required'    => true,
                'attr'        => [
                    'placeholder' => 'e.g. SUMMER25 (or leave AUTO to generate)',
                    'class'       => 'form-control text-uppercase',
                ],
                'constraints' => [new NotBlank(message: 'Code is required')],
            ])
            ->add('value', NumberType::class, [
                'label'       => 'Discount Value (€)',
                'required'    => true,
                'scale'       => 2,
                'attr'        => [
                    'placeholder' => 'e.g. 20.00',
                    'class'       => 'form-control',
                    'min'         => 0.01,
                    'step'        => '0.01',
                ],
                'constraints' => [
                    new NotBlank(message: 'Value is required'),
                    new Positive(message: 'Value must be positive'),
                ],
            ])
            ->add('expiresAt', DateType::class, [
                'label'    => 'Expires At (optional)',
                'required' => false,
                'widget'   => 'single_text',
                'attr'     => ['class' => 'form-control'],
            ]);
    }

    public function configureOptions(OptionsResolver $resolver): void
    {
        $resolver->setDefaults([
            'data_class' => VoucherCode::class,
        ]);
    }
}