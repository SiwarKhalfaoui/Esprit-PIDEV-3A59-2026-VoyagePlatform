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

class AccommodationType extends AbstractType
{
    public function buildForm(FormBuilderInterface $builder, array $options): void
    {
        $builder
            ->add('name', TextType::class, [
                'label' => 'Name',
            ])
            ->add('type', TextType::class, [
                'label' => 'Type (e.g., hotel, apartment, hostel)',
            ])
            ->add('address', TextType::class, [
                'label' => 'Address',
            ])
            ->add('price', NumberType::class, [
                'label' => 'Price',
                'scale' => 2,
            ])
            ->add('destination', EntityType::class, [
                'class' => Destination::class,
                'choice_label' => 'name', // Display destination name in select
                'label' => 'Destination',
            ]);
    }

    public function configureOptions(OptionsResolver $resolver): void
    {
        $resolver->setDefaults([
            'data_class' => Accommodation::class,
        ]);
    }
}