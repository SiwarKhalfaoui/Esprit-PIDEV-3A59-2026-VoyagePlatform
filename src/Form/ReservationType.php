<?php

namespace App\Form;

use App\Entity\Reservation;
use App\Entity\Trip;
use Symfony\Bridge\Doctrine\Form\Type\EntityType;
use Symfony\Component\Form\AbstractType;
use Symfony\Component\Form\Extension\Core\Type\ChoiceType;
use Symfony\Component\Form\FormBuilderInterface;
use Symfony\Component\OptionsResolver\OptionsResolver;

class ReservationType extends AbstractType
{
    public function buildForm(FormBuilderInterface $builder, array $options): void
    {
        $builder
            ->add('trip', EntityType::class, [
                'class' => Trip::class,
                'choice_label' => 'destination',
                'placeholder' => 'Choisissez un voyage',
                'label' => 'Voyage',
                'attr' => ['data-field' => 'trip']
            ])
            ->add('nbPersons', null, [
                'label' => 'Nombre de personnes',
                'attr' => [
                    'min' => 1,
                    'max' => 10,
                    'placeholder' => 'Ex: 2',
                    'data-field' => 'nbPersons'
                ]
            ])
            ->add('paymentMethod', ChoiceType::class, [
                'label' => 'Mode de paiement',
                'choices' => [
                    'Carte bancaire' => 'card',
                    'PayPal' => 'paypal',
                    'Espèces' => 'cash',
                ],
                'placeholder' => 'Choisissez un mode de paiement',
                'attr' => ['data-field' => 'paymentMethod']
            ]);
    }

    public function configureOptions(OptionsResolver $resolver): void
    {
        $resolver->setDefaults([
            'data_class' => Reservation::class,
        ]);
    }
}