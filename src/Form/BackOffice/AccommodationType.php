<?php

namespace App\Form;

use App\Entity\Accommodation;
use App\Entity\Destination;
use Symfony\Component\Form\AbstractType;
use Symfony\Component\Form\FormBuilderInterface;
use Symfony\Component\OptionsResolver\OptionsResolver;
use Symfony\Component\Form\Extension\Core\Type\TextType;
use Symfony\Component\Form\Extension\Core\Type\NumberType;
use Symfony\Bridge\Doctrine\Form\Type\EntityType;
use Symfony\Component\Validator\Constraints as Assert;
use Vich\UploaderBundle\Form\Type\VichImageType;

class AccommodationType extends AbstractType
{
    public function buildForm(FormBuilderInterface $builder, array $options): void
    {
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
            ])

            ->add('type', TextType::class, [
                'label' => 'Type (e.g., hotel, apartment, hostel)',
                'required' => true,
                'constraints' => [
                    new Assert\NotBlank(['message' => 'Type is required.']),
                    new Assert\Length([
                        'min' => 2,
                        'max' => 255,
                        'minMessage' => 'Type must be at least {{ limit }} characters.',
                        'maxMessage' => 'Type cannot be longer than {{ limit }} characters.',
                    ]),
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
            ])

            ->add('price', NumberType::class, [
                'label' => 'Price',
                'required' => true,
                'scale' => 2,
                'html5' => true,
                'constraints' => [
                    new Assert\NotNull(['message' => 'Price is required.']),
                    new Assert\Type([
                        'type' => 'numeric',
                        'message' => 'Price must be a number.',
                    ]),
                    new Assert\Positive([
                        'message' => 'Price must be greater than 0.',
                    ]),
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
            ]);
    }

    public function configureOptions(OptionsResolver $resolver): void
    {
        $resolver->setDefaults([
            'data_class' => Accommodation::class,
        ]);
    }
}
