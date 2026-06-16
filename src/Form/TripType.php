<?php

namespace App\Form;

use App\Entity\Trip;
use Symfony\Component\Form\AbstractType;
use Symfony\Component\Form\FormBuilderInterface;
use Symfony\Component\OptionsResolver\OptionsResolver;

use Symfony\Component\Form\Extension\Core\Type\TextType;
use Symfony\Component\Form\Extension\Core\Type\NumberType;
use Symfony\Component\Form\Extension\Core\Type\DateTimeType;
use Symfony\Component\Form\Extension\Core\Type\TextareaType;
use Symfony\Component\Form\Extension\Core\Type\ChoiceType;

class TripType extends AbstractType
{
    public function buildForm(FormBuilderInterface $builder, array $options): void
    {
        $builder
            ->add('destination', TextType::class, [
                'label' => 'Destination',
                'attr' => [
                    'maxlength'   => 100,
                    'pattern'     => "[\\p{L}\\s\\-’']+",
                    'title'       => "Lettres, espaces, tirets et apostrophes uniquement.",
                    'placeholder' => 'Ex : Paris',
                    'class'       => 'form-control',
                ],
            ])

            ->add('price', NumberType::class, [
                'label' => 'Prix (DT)',
                'html5' => true,
                'scale' => 2,
                'attr'  => [
                    'min'        => 0,
                    'step'       => '0.01',
                    'inputmode'  => 'decimal',
                    'placeholder'=> '0.00',
                    'class'      => 'form-control',
                ],
            ])

            # 👉 NEW FIELD: Devise cible (non-mapped)
            ->add('targetCurrency', ChoiceType::class, [
                'label' => 'Devise cible',
                'mapped' => false,
                'required' => false,
                'placeholder' => 'EUR',
                'choices' => [
                    'EUR (€)' => 'EUR',
                    'USD ($)' => 'USD',
                    'GBP (£)' => 'GBP',
                    'CAD (C$)' => 'CAD',
                    'SAR (﷼)' => 'SAR',
                ],
                'data' => 'EUR',
                'attr' => ['class' => 'form-select'],
            ])

            ->add('startDate', DateTimeType::class, [
                'label'  => 'Start date',
                'widget' => 'single_text',
                'input'  => 'datetime_immutable',
                'html5'  => true,
                'attr'   => ['class' => 'form-control'],
            ])

            ->add('endDate', DateTimeType::class, [
                'label'  => 'End date',
                'widget' => 'single_text',
                'input'  => 'datetime_immutable',
                'html5'  => true,
                'attr'   => ['class' => 'form-control'],
            ])

            ->add('description', TextareaType::class, [
                'label'    => 'Description',
                'required' => false,
                'attr'     => [
                    'rows' => 4,
                    'maxlength' => 1000,
                    'class' => 'form-control',
                ],
            ])
        ;
    }

    public function configureOptions(OptionsResolver $resolver): void
    {
        $resolver->setDefaults([
            'data_class' => Trip::class,
            'csrf_protection' => true,
        ]);
    }
}