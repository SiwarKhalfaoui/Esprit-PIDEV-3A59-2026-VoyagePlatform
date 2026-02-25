<?php

namespace App\Form\BackOffice;

use App\Entity\Guide;
use App\Entity\Tour;
use App\Entity\TourCategory;
use Symfony\Bridge\Doctrine\Form\Type\EntityType;
use Symfony\Component\Form\AbstractType;
use Symfony\Component\Form\FormBuilderInterface;
use Symfony\Component\OptionsResolver\OptionsResolver;
use Symfony\Component\Form\Extension\Core\Type\CollectionType;
use App\Form\TourPhotoType;
use App\Form\TourScheduleType;

class TourType extends AbstractType
{
    public function buildForm(FormBuilderInterface $builder, array $options): void
    {
        $builder
            ->add('title')
            ->add('description')
            ->add('price')
            ->add('duration')
            ->add('location')
            ->add('isActive')
           ->add('guide', EntityType::class, [
    'class' => Guide::class,
    'choice_label' => function (Guide $guide) {
        return $guide->getFirstName() . ' ' . $guide->getLastName();
    },
    'placeholder' => 'Select a guide',
])
->add('category', EntityType::class, [
    'class' => TourCategory::class,
    'choice_label' => 'name', 
    'placeholder' => 'Select a category',
])

            ->add('schedules', CollectionType::class, [
                'entry_type' => TourScheduleType::class,
                'allow_add' => true,
                'allow_delete' => true,
                'by_reference' => false,
                'prototype' => true,
                'label' => false,
            ])
            ->add('photos', CollectionType::class, [
    'entry_type' => TourPhotoType::class,
    'allow_add' => true,
    'by_reference' => false,
]);
    }

    public function configureOptions(OptionsResolver $resolver): void
    {
        $resolver->setDefaults([
            'data_class' => Tour::class,
        ]);
    }
}
