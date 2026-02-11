<?php

namespace App\Form;

use App\Entity\Room;
use App\Entity\Accommodation;
use Symfony\Component\Form\AbstractType;
use Symfony\Component\Form\FormBuilderInterface;
use Symfony\Component\OptionsResolver\OptionsResolver;
use Symfony\Component\Form\Extension\Core\Type\IntegerType;
use Symfony\Component\Form\Extension\Core\Type\NumberType;
use Symfony\Component\Form\Extension\Core\Type\CheckboxType;
use Symfony\Bridge\Doctrine\Form\Type\EntityType;
use Symfony\Component\Validator\Constraints as Assert;

class RoomType extends AbstractType
{
    public function buildForm(FormBuilderInterface $builder, array $options): void
    {
        $builder
            ->add('roomnumber', IntegerType::class, [
                'label' => 'Numéro de chambre',
                'required' => true,
                'constraints' => [
                    new Assert\NotNull(['message' => 'Room number is required.']),
                    new Assert\Type(['type' => 'integer', 'message' => 'Room number must be an integer.']),
                    new Assert\Positive(['message' => 'Room number must be greater than 0.']),
                ],
            ])

            ->add('capacity', IntegerType::class, [
                'label' => 'Capacité',
                'required' => true,
                'constraints' => [
                    new Assert\NotNull(['message' => 'Capacity is required.']),
                    new Assert\Type(['type' => 'integer', 'message' => 'Capacity must be an integer.']),
                    new Assert\Positive(['message' => 'Capacity must be greater than 0.']),
                    new Assert\Range([
                        'min' => 1,
                        'max' => 50,
                        'notInRangeMessage' => 'Capacity must be between {{ min }} and {{ max }}.',
                    ]),
                ],
            ])

            ->add('price', NumberType::class, [
                'label' => 'Prix par nuit',
                'required' => true,
                'scale' => 2,
                'html5' => true,
                'constraints' => [
                    new Assert\NotNull(['message' => 'Price is required.']),
                    new Assert\Type(['type' => 'numeric', 'message' => 'Price must be a number.']),
                    new Assert\Positive(['message' => 'Price must be greater than 0.']),
                ],
            ])

            ->add('isAvailable', CheckboxType::class, [
                'label' => 'Disponible',
                'required' => false,
            ])

            ->add('accommodation', EntityType::class, [
                'class' => Accommodation::class,
                'choice_label' => 'name',
                'label' => 'Hébergement',
                'placeholder' => 'Select an accommodation',
                'required' => true,
                'constraints' => [
                    new Assert\NotBlank(['message' => 'Accommodation is required.']),
                ],
            ]);
    }

    public function configureOptions(OptionsResolver $resolver): void
    {
        $resolver->setDefaults([
            'data_class' => Room::class,
        ]);
    }
}
