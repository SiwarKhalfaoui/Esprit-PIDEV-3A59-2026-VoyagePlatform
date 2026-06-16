<?php

namespace App\Form;

use App\Entity\Amenity;
use Symfony\Bridge\Doctrine\Form\Type\EntityType;
use Symfony\Component\Form\AbstractType;
use Symfony\Component\Form\FormBuilderInterface;
use Symfony\Component\OptionsResolver\OptionsResolver;

class AccommodationAmenitiesManageType extends AbstractType
{
    public function buildForm(FormBuilderInterface $builder, array $options): void
    {
        $builder->add('amenities', EntityType::class, [
            'class' => Amenity::class,
            'choice_label' => 'name',
            'multiple' => true,
            'expanded' => true, // ✅ checkboxes
            'required' => false,
            'label' => 'Select amenities',
        ]);
    }

    public function configureOptions(OptionsResolver $resolver): void
    {
        $resolver->setDefaults([
            // we’re using a plain array, not an entity
            'data_class' => null,
        ]);
    }
}
