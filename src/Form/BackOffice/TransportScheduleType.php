<?php

namespace App\Form\BackOffice;

use App\Entity\TransportSchedule;
use Symfony\Component\Form\AbstractType;
use Symfony\Component\Form\Extension\Core\Type\ChoiceType;
use Symfony\Component\Form\Extension\Core\Type\DateTimeType;
use Symfony\Component\Form\Extension\Core\Type\DateType;
use Symfony\Component\Form\Extension\Core\Type\IntegerType;
use Symfony\Component\Form\FormBuilderInterface;
use Symfony\Component\OptionsResolver\OptionsResolver;

class TransportScheduleType extends AbstractType
{
    public function buildForm(FormBuilderInterface $builder, array $options): void
    {
        $builder
            ->add('departureDate', DateType::class, [
                'label' => 'Date de départ',
                'widget' => 'single_text',
                'attr' => ['class' => 'form-control']
            ])
            ->add('departureTime', DateTimeType::class, [
                'label' => 'Heure de départ',
                'widget' => 'single_text',
                'attr' => ['class' => 'form-control']
            ])
            ->add('arrivalTime', DateTimeType::class, [
                'label' => "Heure d'arrivée",
                'widget' => 'single_text',
                'attr' => ['class' => 'form-control']
            ])
            ->add('availableSeats', IntegerType::class, [
                'label' => 'Places disponibles',
                'attr' => [
                    'class' => 'form-control',
                    'min' => 0,
                    'max' => 500
                ]
            ])
            ->add('status', ChoiceType::class, [
                'label' => 'Statut',
                'choices' => [
                    'Programmé' => 'scheduled',
                    'Retardé' => 'delayed',
                    'Annulé' => 'cancelled',
                    'Terminé' => 'completed',
                ],
                'attr' => ['class' => 'form-select']
            ])
        ;
    }

    public function configureOptions(OptionsResolver $resolver): void
    {
        $resolver->setDefaults([
            'data_class' => TransportSchedule::class,
        ]);
    }
}
