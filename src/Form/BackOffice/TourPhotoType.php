<?php

namespace App\Form;

use App\Entity\TourPhoto;
use Symfony\Component\Form\AbstractType;
use Symfony\Component\Form\FormBuilderInterface;
use Symfony\Component\OptionsResolver\OptionsResolver;
use Symfony\Component\Form\Extension\Core\Type\FileType;
use Symfony\Component\Form\Extension\Core\Type\TextType;

class TourPhotoType extends AbstractType
{
    public function buildForm(FormBuilderInterface $builder, array $options): void
    {
     $builder->add('imageFile', FileType::class, [
    'label' => 'Image',
    'required' => false,
])
        ->add('caption', TextType::class, [
                'required' => false,
                'label' => 'Caption',
                'attr' => ['class' => 'form-control'],
            ]);
    }

    public function configureOptions(OptionsResolver $resolver): void
    {
        $resolver->setDefaults([
            'data_class' => TourPhoto::class,
        ]);
    }
}
