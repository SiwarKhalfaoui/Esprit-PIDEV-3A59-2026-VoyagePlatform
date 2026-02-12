<?php

namespace App\Form\BackOffice;

use App\Entity\Transport;
use Symfony\Component\Form\AbstractType;
use Symfony\Component\Form\Extension\Core\Type\ChoiceType;
use Symfony\Component\Form\Extension\Core\Type\CollectionType;
use Symfony\Component\Form\Extension\Core\Type\IntegerType;
use Symfony\Component\Form\Extension\Core\Type\MoneyType;
use Symfony\Component\Form\Extension\Core\Type\TextareaType;
use Symfony\Component\Form\Extension\Core\Type\TextType;
use Symfony\Component\Form\Extension\Core\Type\UrlType;
use Symfony\Component\Form\FormBuilderInterface;
use Symfony\Component\OptionsResolver\OptionsResolver;
use Vich\UploaderBundle\Form\Type\VichFileType;

class TransportType extends AbstractType
{
    public function buildForm(FormBuilderInterface $builder, array $options): void
    {
        $builder
            ->add('type', ChoiceType::class, [
                'label' => 'Type de transport',
                'choices' => [
                    'Avion ✈️' => 'plane',
                    'Train 🚆' => 'train',
                    'Bus 🚌' => 'bus',
                    'Ferry ⛴️' => 'ferry',
                    'Location de voiture 🚗' => 'car_rental',
                ],
                'attr' => ['class' => 'form-select'],
                'placeholder' => 'Choisissez un type...'
            ])
            ->add('companyName', TextType::class, [
                'label' => 'Nom de la compagnie',
                'attr' => [
                    'class' => 'form-control',
                    'placeholder' => 'Ex: Air France, SNCF...'
                ]
            ])
            ->add('departureCity', TextType::class, [
                'label' => 'Ville de départ',
                'attr' => [
                    'class' => 'form-control',
                    'placeholder' => 'Ex: Paris, Tunis...'
                ]
            ])
            ->add('arrivalCity', TextType::class, [
                'label' => "Ville d'arrivée",
                'attr' => [
                    'class' => 'form-control',
                    'placeholder' => 'Ex: Lyon, Marseille...'
                ]
            ])
            ->add('price', MoneyType::class, [
                'label' => 'Prix de base (€)',
                'currency' => 'EUR',
                'attr' => [
                    'class' => 'form-control',
                    'placeholder' => '0.00'
                ],
                'help' => 'Prix moyen, peut varier selon les horaires'
            ])
            ->add('durationMinutes', IntegerType::class, [
                'label' => 'Durée (en minutes)',
                'required' => false,
                'attr' => [
                    'class' => 'form-control',
                    'placeholder' => 'Ex: 120 pour 2h',
                    'min' => 0
                ],
                'help' => 'Laissez vide si non applicable'
            ])
            ->add('availableSeats', IntegerType::class, [
                'label' => 'Capacité totale du transport',
                'attr' => [
                    'class' => 'form-control',
                    'placeholder' => 'Ex: 50',
                    'min' => 1,
                    'max' => 500
                ],
                'help' => 'Nombre total de sièges disponibles dans ce transport'
            ])
            ->add('description', TextareaType::class, [
                'label' => 'Description',
                'required' => false,
                'attr' => [
                    'class' => 'form-control',
                    'rows' => 4,
                    'placeholder' => 'Décrivez les services et commodités...'
                ]
            ])
            
            // AMENITIES / SERVICES SELECTION
            ->add('amenities', ChoiceType::class, [
                'label' => 'Services inclus',
                'choices' => [
                    'Wi-Fi gratuit' => 'wifi',
                    'Climatisation' => 'air_conditioning',
                    'Sièges confortables' => 'comfortable_seats',
                    'Toilettes à bord' => 'toilets',
                    'Prises électriques' => 'power_outlets',
                    'Bagages inclus' => 'luggage_included',
                    'Service de repas' => 'meal_service',
                    'Divertissement à bord' => 'entertainment',
                ],
                'multiple' => true,
                'expanded' => true,
                'required' => false,
                'help' => 'Sélectionnez tous les services disponibles dans ce transport',
                'label_attr' => ['class' => 'font-weight-bold'],
            ])
            
            ->add('imageFile', VichFileType::class, [
                'label' => 'Image du transport',
                'required' => false,
                'allow_delete' => true,
                'delete_label' => 'Supprimer l\'image',
                'download_label' => 'Télécharger',
                'download_uri' => true,
                'asset_helper' => true,
                'attr' => ['class' => 'form-control'],
                'help' => 'Format JPG, PNG (max 2MB)'
            ])
            ->add('imageUrl', UrlType::class, [
                'label' => "OU URL de l'image",
                'required' => false,
                'attr' => [
                    'class' => 'form-control',
                    'placeholder' => 'https://example.com/image.jpg'
                ],
                'help' => 'Alternative : insérer une URL externe'
            ])
            // Collection d'horaires
            ->add('schedules', CollectionType::class, [
                'entry_type' => TransportScheduleType::class,
                'entry_options' => ['label' => false],
                'allow_add' => true,
                'allow_delete' => true,
                'by_reference' => false,
                'label' => 'Horaires disponibles',
                'attr' => [
                    'class' => 'schedules-collection'
                ]
            ])
        ;
    }

    public function configureOptions(OptionsResolver $resolver): void
    {
        $resolver->setDefaults([
            'data_class' => Transport::class,
        ]);
    }
}
