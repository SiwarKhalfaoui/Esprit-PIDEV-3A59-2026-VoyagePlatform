<?php

namespace App\Form\FrontOffice;

use App\Entity\Booking;
use App\Entity\TransportSchedule;
use Symfony\Bridge\Doctrine\Form\Type\EntityType;
use Symfony\Component\Form\AbstractType;
use Symfony\Component\Form\Extension\Core\Type\EmailType;
use Symfony\Component\Form\Extension\Core\Type\IntegerType;
use Symfony\Component\Form\Extension\Core\Type\TelType;
use Symfony\Component\Form\Extension\Core\Type\TextareaType;
use Symfony\Component\Form\Extension\Core\Type\TextType;
use Symfony\Component\Form\FormBuilderInterface;
use Symfony\Component\OptionsResolver\OptionsResolver;
use Symfony\Component\Validator\Constraints as Assert;

class BookingType extends AbstractType
{
    public function buildForm(FormBuilderInterface $builder, array $options): void
    {
        $builder
            ->add('customerName', TextType::class, [
                'label' => 'Nom complet',
                'attr' => [
                    'placeholder' => 'Votre nom complet',
                    'class' => 'form-control'
                ],
                'constraints' => [
                    new Assert\NotBlank(['message' => 'Le nom est obligatoire']),
                    new Assert\Length([
                        'min' => 3,
                        'max' => 255,
                        'minMessage' => 'Le nom doit contenir au moins {{ limit }} caractères',
                        'maxMessage' => 'Le nom ne peut pas dépasser {{ limit }} caractères'
                    ])
                ]
            ])
            ->add('customerEmail', EmailType::class, [
                'label' => 'Adresse email',
                'attr' => [
                    'placeholder' => 'votre@email.com',
                    'class' => 'form-control'
                ],
                'constraints' => [
                    new Assert\NotBlank(['message' => 'L\'email est obligatoire']),
                    new Assert\Email(['message' => 'L\'email {{ value }} n\'est pas valide'])
                ]
            ])
            ->add('customerPhone', TelType::class, [
                'label' => 'Numéro de téléphone',
                'attr' => [
                    'placeholder' => '+216 XX XXX XXX',
                    'class' => 'form-control'
                ],
                'constraints' => [
                    new Assert\NotBlank(['message' => 'Le téléphone est obligatoire']),
                    new Assert\Regex([
                        'pattern' => '/^[+]?[(]?[0-9]{1,4}[)]?[-\s\.]?[(]?[0-9]{1,4}[)]?[-\s\.]?[0-9]{1,9}$/',
                        'message' => 'Numéro de téléphone invalide'
                    ])
                ]
            ])
            ->add('numberOfPassengers', IntegerType::class, [
                'label' => 'Nombre de passagers',
                'attr' => [
                    'min' => 1,
                    'class' => 'form-control passenger-input'
                ],
                'constraints' => [
                    new Assert\NotBlank(['message' => 'Le nombre de passagers est obligatoire']),
                    new Assert\Positive(['message' => 'Le nombre doit être positif']),
                    new Assert\Range([
                        'min' => 1,
                        'max' => 50,
                        'notInRangeMessage' => 'Le nombre doit être entre {{ min }} et {{ max }}'
                    ])
                ]
            ])
            ->add('specialRequests', TextareaType::class, [
                'label' => 'Demandes spéciales',
                'required' => false,
                'attr' => [
                    'placeholder' => 'Avez-vous des demandes particulières ? (optionnel)',
                    'rows' => 4,
                    'class' => 'form-control',
                    'maxlength' => 1000
                ],
                'constraints' => [
                    new Assert\Length([
                        'max' => 1000,
                        'maxMessage' => 'Les demandes ne peuvent pas dépasser {{ limit }} caractères'
                    ])
                ]
            ])
        ;

        // Schedule field - only if we're using embedded form approach
        // Otherwise, we'll pass schedule ID via route parameter
        if ($options['include_schedule']) {
            $builder->add('schedule', EntityType::class, [
                'class' => TransportSchedule::class,
                'choice_label' => function(TransportSchedule $schedule) {
                    return sprintf(
                        '%s à %s (%d places)',
                        $schedule->getDepartureDate()->format('d/m/Y'),
                        $schedule->getDepartureTime()->format('H:i'),
                        $schedule->getAvailableSeats()
                    );
                },
                'label' => 'Horaire sélectionné',
                'attr' => ['class' => 'form-control'],
                'required' => true
            ]);
        }
    }

    public function configureOptions(OptionsResolver $resolver): void
    {
        $resolver->setDefaults([
            'data_class' => Booking::class,
            'include_schedule' => false, // Set to true if you want schedule selector in form
             'csrf_protection' => false,
        ]);
    }
}