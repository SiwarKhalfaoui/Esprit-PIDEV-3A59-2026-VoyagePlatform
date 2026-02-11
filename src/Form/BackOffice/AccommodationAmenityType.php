<?php

namespace App\Form;

use App\Entity\AccommodationAmenity;
use App\Entity\Accommodation;
use App\Entity\Amenity;
use Symfony\Component\Form\AbstractType;
use Symfony\Component\Form\FormBuilderInterface;
use Symfony\Component\OptionsResolver\OptionsResolver;
use Symfony\Bridge\Doctrine\Form\Type\EntityType;

class AccommodationAmenityType extends AbstractType
{
    public function buildForm(FormBuilderInterface $builder, array $options): void
    {
        $builder
            ->add('accommodation', EntityType::class, [
                'class' => Accommodation::class,
                'choice_label' => 'name', // Display accommodation name
                'label' => 'Accommodation',
            ])
            ->add('amenity', EntityType::class, [
                'class' => Amenity::class,
                'choice_label' => 'name', // Display amenity name
                'label' => 'Amenity',
            ]);
    }

    public function configureOptions(OptionsResolver $resolver): void
    {
        $resolver->setDefaults([
            'data_class' => AccommodationAmenity::class,
        ]);
    }
}