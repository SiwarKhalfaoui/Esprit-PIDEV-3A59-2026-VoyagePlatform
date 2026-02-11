<?php

namespace App\Form;

use App\Entity\Room;
use App\Entity\Accommodation;
use Symfony\Component\Form\AbstractType;
use Symfony\Component\Form\FormBuilderInterface;
use Symfony\Component\OptionsResolver\OptionsResolver;
use Symfony\Component\Form\Extension\Core\Type\TextType;
use Symfony\Component\Form\Extension\Core\Type\IntegerType;
use Symfony\Component\Form\Extension\Core\Type\NumberType;
use Symfony\Component\Form\Extension\Core\Type\CheckboxType;
use Symfony\Bridge\Doctrine\Form\Type\EntityType;

class RoomType extends AbstractType
{
    public function buildForm(FormBuilderInterface $builder, array $options): void
    {
        $builder
            ->add('roomNumber', TextType::class, [
                'label' => 'Room Number',
            ])
            ->add('capacity', IntegerType::class, [
                'label' => 'Capacity',
            ])
            ->add('price', NumberType::class, [
                'label' => 'Price',
                'scale' => 2,
            ])
            ->add('isAvailable', CheckboxType::class, [
                'label' => 'Is Available?',
                'required' => false,
            ])
            ->add('accommodation', EntityType::class, [
                'class' => Accommodation::class,
                'choice_label' => 'name', // Display accommodation name in select
                'label' => 'Accommodation',
            ]);
    }

    public function configureOptions(OptionsResolver $resolver): void
    {
        $resolver->setDefaults([
            'data_class' => Room::class,
        ]);
    }
}