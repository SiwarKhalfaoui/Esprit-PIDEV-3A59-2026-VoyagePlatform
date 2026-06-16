<?php

namespace App\Form;

use App\Entity\Accommodation;
use App\Entity\Destination;
use Symfony\Component\Form\AbstractType;
use Symfony\Component\Form\FormBuilderInterface;
use Symfony\Component\OptionsResolver\OptionsResolver;

use Symfony\Component\Form\Extension\Core\Type\TextType;
use Symfony\Component\Form\Extension\Core\Type\NumberType;
use Symfony\Component\Form\Extension\Core\Type\ChoiceType;

use Symfony\Bridge\Doctrine\Form\Type\EntityType;
use Symfony\Component\Validator\Constraints as Assert;
use Vich\UploaderBundle\Form\Type\VichImageType;

class AccommodationType extends AbstractType
{
    public function buildForm(FormBuilderInterface $builder, array $options): void
    {
        $typeChoices = [
            'Hotel' => 'Hotel',
            'Resort' => 'Resort',
            'Villa' => 'Villa',
            'Apartment' => 'Apartment',
            'Hostel' => 'Hostel',
            'Guesthouse' => 'Guesthouse',
            'Bed & Breakfast' => 'Bed & Breakfast',
            'Motel' => 'Motel',
            'Lodge' => 'Lodge',
            'Cottage' => 'Cottage',
            'Chalet' => 'Chalet',
            'Riad' => 'Riad',
            'Camp' => 'Camp',
            'Glamping' => 'Glamping',
            'Boutique Hotel' => 'Boutique Hotel',
            'Serviced Apartment' => 'Serviced Apartment',
            'Vacation Home' => 'Vacation Home',
            'Farm Stay' => 'Farm Stay',
            'Houseboat' => 'Houseboat',
        ];

        $builder
            ->add('name', TextType::class, [
                'label' => 'Name',
                'required' => true,
                'constraints' => [
                    new Assert\NotBlank(['message' => 'Name is required.']),
                    new Assert\Length([
                        'min' => 2,
                        'max' => 255,
                        'minMessage' => 'Name must be at least {{ limit }} characters.',
                        'maxMessage' => 'Name cannot be longer than {{ limit }} characters.',
                    ]),
                ],
                'attr' => [
                    'class' => 'form-control',
                    'placeholder' => "Nom de l'hébergement",
                ],
            ])

            ->add('type', ChoiceType::class, [
                'label' => 'Type',
                'required' => true,
                'placeholder' => 'Select a type',
                'choices' => $typeChoices,
                'constraints' => [
                    new Assert\NotBlank(['message' => 'Type is required.']),
                ],
                'attr' => [
                    'class' => 'form-control select2-type',
                ],
            ])

            ->add('address', TextType::class, [
                'label' => 'Address',
                'required' => true,
                'constraints' => [
                    new Assert\NotBlank(['message' => 'Address is required.']),
                    new Assert\Length([
                        'min' => 5,
                        'max' => 255,
                        'minMessage' => 'Address must be at least {{ limit }} characters.',
                        'maxMessage' => 'Address cannot be longer than {{ limit }} characters.',
                    ]),
                ],
                'attr' => [
                    'class' => 'form-control',
                    'placeholder' => 'Adresse complète',
                    'id' => 'accommodation_address', // ✅ For map geocoding
                ],
            ])

            // ✅ NEW: Latitude field
            ->add('latitude', NumberType::class, [
                'label' => 'Latitude',
                'required' => false,
                'scale' => 6,
                'attr' => [
                    'class' => 'form-control',
                    'placeholder' => '36.8065',
                    'readonly' => true, // Auto-filled from map
                    'id' => 'accommodation_latitude',
                ],
            ])

            // ✅ NEW: Longitude field
            ->add('longitude', NumberType::class, [
                'label' => 'Longitude',
                'required' => false,
                'scale' => 6,
                'attr' => [
                    'class' => 'form-control',
                    'placeholder' => '10.1815',
                    'readonly' => true, // Auto-filled from map
                    'id' => 'accommodation_longitude',
                ],
            ])

            ->add('destination', EntityType::class, [
                'class' => Destination::class,
                'choice_label' => 'name',
                'label' => 'Destination',
                'placeholder' => 'Select a destination',
                'required' => true,
                'constraints' => [
                    new Assert\NotBlank(['message' => 'Destination is required.']),
                ],
                'attr' => [
                    'class' => 'form-control select2-destination',
                ],
            ])

            ->add('imageFile', VichImageType::class, [
                'label' => 'Image',
                'required' => false,
                'allow_delete' => false,
                'download_uri' => false,
                'image_uri' => true,
                'constraints' => [
                    new Assert\File([
                        'maxSize' => '5M',
                        'mimeTypes' => [
                            'image/jpeg',
                            'image/png',
                            'image/webp',
                        ],
                        'mimeTypesMessage' => 'Please upload a valid image (JPG, PNG, WEBP).',
                    ]),
                ],
                'attr' => [
                    'class' => 'form-control',
                ],
            ]);
    }

    public function configureOptions(OptionsResolver $resolver): void
    {
        $resolver->setDefaults([
            'data_class' => Accommodation::class,
        ]);
    }
}