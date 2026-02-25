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
            // Relation vers Trip (utilise les enregistrements de la table trip)
            ->add('trip', EntityType::class, [
                'class'        => Trip::class,
                'choice_label' => 'destination',     // ce qui s'affiche dans la liste
                'placeholder'  => 'Choisissez un voyage',
                'label'        => 'Trip',
            ])

            // Si plus tard tu ajoutes Hotel/Room :
            // ->add('room', EntityType::class, [
            //     'class' => Room::class,
            //     'choice_label' => 'roomNumber',
            //     'placeholder' => 'Choisissez une chambre',
            // ])

            ->add('nbPersons', null, [
                'label' => 'Nb persons',
                'attr'  => ['min' => 1],
            ])

            ->add('paymentMethod', ChoiceType::class, [
                'label'    => 'Payment method',
                'choices'  => [
                    'Carte bancaire' => 'card',
                    'PayPal'         => 'paypal',
                    'Cash'           => 'cash',
                ],
                'placeholder' => 'Choisissez un mode de paiement',
            ]);

        // IMPORTANT : Ne PAS exposer ces champs ici (gérés côté serveur dans le contrôleur)
        // - user
        // - dateReservation
        // - status
        // - totalPrice
    }

    public function configureOptions(OptionsResolver $resolver): void
    {
        $resolver->setDefaults([
            'data_class' => Reservation::class,
        ]);
    }
}