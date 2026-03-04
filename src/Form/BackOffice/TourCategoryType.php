<?php

namespace App\Form\BackOffice;

use App\Entity\TourCategory;
use Symfony\Component\Form\AbstractType;
use Symfony\Component\Form\Extension\Core\Type\NumberType;
use Symfony\Component\Form\Extension\Core\Type\TextType;
use Symfony\Component\Form\FormBuilderInterface;
use Symfony\Component\OptionsResolver\OptionsResolver;
use Symfony\Component\Validator\Constraints as Assert;

class TourCategoryType extends AbstractType
{
    public function buildForm(FormBuilderInterface $builder, array $options): void
    {
        $builder
            ->add('name', TextType::class, [
                'trim' => true,
                'required' => true,
                'attr' => [
                    'maxlength' => 100,
                    'placeholder' => 'Category name',
                ],
                'constraints' => [
                    new Assert\NotBlank(message: 'Category name is required.'),
                    new Assert\Length(min: 2, max: 100, minMessage: 'Min 2 characters', maxMessage: 'Max 100 characters'),
                    new Assert\Regex(pattern: '/^[\pL\pN\s\-_]+$/u', message: 'Only letters, numbers, spaces, - and _ are allowed.'),
                ],
            ])
            ->add('minPrice', NumberType::class, [
                'required' => true,
                'html5' => true,
                'scale' => 2,
                'input' => 'string',
                'attr' => [
                    'min' => 0,
                    'step' => '0.01',
                    'placeholder' => 'Min price (TND)',
                ],
                'constraints' => [
                    new Assert\NotBlank(message: 'Min price is required.'),
                    new Assert\Type(type: 'numeric', message: 'Min price must be a number.'),
                    new Assert\PositiveOrZero(message: 'Min price must be >= 0.'),
                ],
            ])
            ->add('maxPrice', NumberType::class, [
                'required' => true,
                'html5' => true,
                'scale' => 2,
                'input' => 'string',
                'attr' => [
                    'min' => 0,
                    'step' => '0.01',
                    'placeholder' => 'Max price (TND)',
                ],
                'constraints' => [
                    new Assert\NotBlank(message: 'Max price is required.'),
                    new Assert\Type(type: 'numeric', message: 'Max price must be a number.'),
                    new Assert\Positive(message: 'Max price must be > 0.'),
                ],
            ]);
    }

    public function configureOptions(OptionsResolver $resolver): void
    {
        $resolver->setDefaults([
            'data_class' => TourCategory::class,
        ]);
    }
}