<?php

namespace App\Form;

use App\Model\TripSearch;
use Symfony\Component\Form\AbstractType;
use Symfony\Component\Form\FormBuilderInterface;
use Symfony\Component\OptionsResolver\OptionsResolver;

use Symfony\Component\Form\Extension\Core\Type\TextType;
use Symfony\Component\Form\Extension\Core\Type\NumberType;
use Symfony\Component\Form\Extension\Core\Type\DateType;
use Symfony\Component\Form\Extension\Core\Type\ChoiceType;
use Symfony\Component\Form\Extension\Core\Type\SubmitType;

class TripSearchType extends AbstractType
{
    public function buildForm(FormBuilderInterface $builder, array $options): void
    {
        $builder
            ->setMethod('GET')
            ->add('q', TextType::class, [
                'label' => 'Destination',
                'required' => false,
                'attr' => [
                    'placeholder' => 'Ex : Paris',
                    'class' => 'form-control',
                ],
            ])
            ->add('minPrice', NumberType::class, [
                'label' => 'Prix min',
                'required' => false,
                'html5' => true,
                'scale' => 2,
                'attr' => ['min' => 0, 'step' => '0.01', 'class' => 'form-control'],
            ])
            ->add('maxPrice', NumberType::class, [
                'label' => 'Prix max',
                'required' => false,
                'html5' => true,
                'scale' => 2,
                'attr' => ['min' => 0, 'step' => '0.01', 'class' => 'form-control'],
            ])
            ->add('startFrom', DateType::class, [
                'label' => 'Début à partir de',
                'required' => false,
                'widget' => 'single_text',
                'html5' => true,
                'input' => 'datetime_immutable',
                'attr' => ['class' => 'form-control'],
            ])
            ->add('endTo', DateType::class, [
                'label' => 'Fin au plus tard',
                'required' => false,
                'widget' => 'single_text',
                'html5' => true,
                'input' => 'datetime_immutable',
                'attr' => ['class' => 'form-control'],
            ])
            ->add('sort', ChoiceType::class, [
                'label' => 'Trier par',
                'required' => false,
                'placeholder' => 'Par défaut',
                'choices' => [
                    'Prix' => 'price',
                    'Début' => 'startDate',
                    'Fin' => 'endDate',
                ],
                'attr' => ['class' => 'form-select'],
            ])
            ->add('direction', ChoiceType::class, [
                'label' => 'Ordre',
                'required' => false,
                'placeholder' => 'Asc',
                'choices' => [
                    'Ascendant' => 'asc',
                    'Descendant' => 'desc',
                ],
                'attr' => ['class' => 'form-select'],
            ])
            ->add('search', SubmitType::class, [
                'label' => 'Rechercher',
                'attr' => ['class' => 'btn btn-primary w-100'],
            ]);
    }

    public function configureOptions(OptionsResolver $resolver): void
    {
        $resolver->setDefaults([
            'data_class' => TripSearch::class,
            'csrf_protection' => false, // GET => inutile
        ]);
    }
}