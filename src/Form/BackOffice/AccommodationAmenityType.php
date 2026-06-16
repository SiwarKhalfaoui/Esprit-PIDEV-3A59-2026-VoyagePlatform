<?php

namespace App\Form;

use App\Entity\AccommodationAmenity;
use App\Entity\Accommodation;
use App\Entity\Amenity;
use Symfony\Component\Form\AbstractType;
use Symfony\Component\Form\FormBuilderInterface;
use Symfony\Component\OptionsResolver\OptionsResolver;
use Symfony\Bridge\Doctrine\Form\Type\EntityType;
use Symfony\Component\Validator\Constraints as Assert;

class AccommodationAmenityType extends AbstractType
{
    public function buildForm(FormBuilderInterface $builder, array $options): void
    {
        $builder
            ->add('accommodation', EntityType::class, [
                'class' => Accommodation::class,
                'choice_label' => 'name',
                'label' => 'Accommodation',
                'placeholder' => 'Select an accommodation',
                'required' => true,
                'invalid_message' => 'Invalid accommodation selected.',
                'constraints' => [
                    new Assert\NotBlank([
                        'message' => 'Accommodation is required.',
                    ]),
                ],
            ])
            ->add('amenity', EntityType::class, [
                'class' => Amenity::class,
                'choice_label' => 'name',
                'label' => 'Amenity',
                'placeholder' => 'Select an amenity',
                'required' => true,
                'invalid_message' => 'Invalid amenity selected.',
                'constraints' => [
                    new Assert\NotBlank([
                        'message' => 'Amenity is required.',
                    ]),
                ],
            ]);
    }

    public function configureOptions(OptionsResolver $resolver): void
    {
        $resolver->setDefaults([
            'data_class' => AccommodationAmenity::class,
        ]);
    }
}
