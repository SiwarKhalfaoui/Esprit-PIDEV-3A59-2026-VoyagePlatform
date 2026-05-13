<?php

namespace App\Form\BackOffice;

use App\Entity\Guide;
use App\Entity\Tour;
use App\Entity\TourCategory;
use App\Form\BackOffice\TourScheduleType;
use Symfony\Bridge\Doctrine\Form\Type\EntityType;
use Symfony\Component\Form\AbstractType;
use Symfony\Component\Form\Extension\Core\Type\CheckboxType;
use Symfony\Component\Form\Extension\Core\Type\CollectionType;
use Symfony\Component\Form\Extension\Core\Type\FileType;
use Symfony\Component\Form\Extension\Core\Type\IntegerType;
use Symfony\Component\Form\Extension\Core\Type\NumberType;
use Symfony\Component\Form\Extension\Core\Type\TextareaType;
use Symfony\Component\Form\Extension\Core\Type\TextType;
use Symfony\Component\Form\FormBuilderInterface;
use Symfony\Component\OptionsResolver\OptionsResolver;
use Symfony\Component\Validator\Constraints as Assert;

class TourType extends AbstractType
{
    public function buildForm(FormBuilderInterface $builder, array $options): void
    {
        $builder
            ->add('title', TextType::class, [
                'trim'     => true,
                'required' => true,
                'attr'     => ['maxlength' => 150, 'placeholder' => 'Tour title'],
            ])
            ->add('description', TextareaType::class, [
                'trim'     => true,
                'required' => true,
                'attr'     => ['maxlength' => 10000, 'rows' => 4, 'placeholder' => 'Tour description'],
            ])
            ->add('price', NumberType::class, [
                'html5'    => true,
                'required' => true,
                'scale'    => 2,
                'input'    => 'string',
                'attr'     => ['min' => 0, 'step' => '0.01', 'placeholder' => 'Price (TND)'],
            ])
            ->add('duration', IntegerType::class, [
                'required' => true,
                'attr'     => ['min' => 1, 'step' => 1, 'placeholder' => 'Number of days'],
            ])
            ->add('location', TextType::class, [
                'trim'     => true,
                'required' => true,
                'attr'     => ['maxlength' => 150, 'placeholder' => 'Location'],
            ])
            ->add('isActive', CheckboxType::class, [
                'required' => false,
            ])
            ->add('guide', EntityType::class, [
                'class'        => Guide::class,
                'required'     => true,
                'choice_label' => fn(Guide $g) => $g->getFirstName() . ' ' . $g->getLastName(),
                'placeholder'  => 'Select a guide',
            ])
            ->add('category', EntityType::class, [
                'class'        => TourCategory::class,
                'required'     => true,
                'choice_label' => 'name',
                'placeholder'  => 'Select a category',
                'choice_attr'  => function (TourCategory $c) {
                    return [
                        'data-min-price' => method_exists($c, 'getMinPrice') ? (string) $c->getMinPrice() : '',
                        'data-max-price' => method_exists($c, 'getMaxPrice') ? (string) $c->getMaxPrice() : '',
                    ];
                },
            ])
            ->add('schedules', CollectionType::class, [
                'entry_type'   => TourScheduleType::class,
                'allow_add'    => true,
                'allow_delete' => true,
                'by_reference' => false,
                'prototype'    => true,
                'label'        => false,
                'constraints'  => [
                    new Assert\Count(min: 1, minMessage: 'At least one schedule is required.'),
                ],
            ])
            ->add('bulkImages', FileType::class, [
                'mapped'      => false,
                'required'    => false,
                'multiple'    => true,
                'label'       => 'Photos (one or multiple)',
                'attr'        => ['accept' => 'image/jpeg,image/png,image/webp'],
                'constraints' => [
                    new Assert\All([
                        new Assert\File(
                            maxSize: '2M',
                            mimeTypes: ['image/jpeg', 'image/png', 'image/webp'],
                            mimeTypesMessage: 'Upload valid images only (JPG, PNG, WEBP).'
                        ),
                    ]),
                ],
            ])
            ->add('locationLat', NumberType::class, [
    'label'    => 'Latitude',
    'required' => false,
    'scale'    => 7,
    'html5'    => true,
    'attr'     => [
        'placeholder' => 'e.g. 36.8565 (Google Maps → right-click → "What\'s here?")',
        'step'        => 'any',
    ],
    'help' => 'Right-click any location on Google Maps → copy the first number',
])

->add('locationLng', NumberType::class, [
    'label'    => 'Longitude',
    'required' => false,
    'scale'    => 7,
    'html5'    => true,
    'attr'     => [
        'placeholder' => 'e.g. 10.3365',
        'step'        => 'any',
    ],
    'help' => 'Right-click any location on Google Maps → copy the second number',
]);
    }

    public function configureOptions(OptionsResolver $resolver): void
    {
        $resolver->setDefaults(['data_class' => Tour::class]);
    }
}