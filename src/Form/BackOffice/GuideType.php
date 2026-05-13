<?php

namespace App\Form\BackOffice;

use App\Entity\Guide;
use Symfony\Component\Form\AbstractType;
use Symfony\Component\Form\Extension\Core\Type\EmailType;
use Symfony\Component\Form\Extension\Core\Type\FileType;
use Symfony\Component\Form\Extension\Core\Type\IntegerType;
use Symfony\Component\Form\Extension\Core\Type\PasswordType;
use Symfony\Component\Form\Extension\Core\Type\TextareaType;
use Symfony\Component\Form\Extension\Core\Type\TextType;
use Symfony\Component\Form\FormBuilderInterface;
use Symfony\Component\OptionsResolver\OptionsResolver;
use Symfony\Component\Validator\Constraints as Assert;

class GuideType extends AbstractType
{
    public function buildForm(FormBuilderInterface $builder, array $options): void
    {
        $isNew = $options['is_new'] ?? true;

        $builder
            ->add('firstName', TextType::class, [
                'attr' => ['placeholder' => 'First name'],
            ])
            ->add('lastName', TextType::class, [
                'attr' => ['placeholder' => 'Last name'],
            ])
            ->add('username', TextType::class, [           // ← was MISSING
                'attr' => ['placeholder' => 'e.g. john_doe'],
                'label' => 'Username',
            ])
            ->add('email', EmailType::class, [
                'attr' => ['placeholder' => 'email@example.com'],
            ])
            ->add('plainPassword', PasswordType::class, [
                'mapped'   => false,
                'required' => $isNew,
                'label'    => $isNew ? 'Password' : 'New password (leave blank to keep current)',
                'attr'     => ['placeholder' => $isNew ? 'Min 6 characters' : 'Leave blank to keep current'],
                'constraints' => $isNew ? [
                    new Assert\NotBlank(message: 'Password is required.'),
                    new Assert\Length(min: 6, minMessage: 'Password must be at least 6 characters.'),
                ] : [],
            ])
            ->add('phone', TextType::class, [
                'required' => true,                        // ← entity has NotBlank
                'attr'     => ['placeholder' => '+216 12 345 678'],
            ])
            ->add('languages', TextType::class, [
                'required' => true,                        // ← entity has NotBlank
                'attr'     => ['placeholder' => 'e.g. Arabic, French, English'],
            ])
            ->add('experienceYears', IntegerType::class, [
                'required' => false,
                'attr'     => ['placeholder' => 'Years of experience', 'min' => 0, 'max' => 60],
            ])
            ->add('bio', TextareaType::class, [
                'required' => true,                        // ← entity has NotBlank + min:10
                'attr'     => ['rows' => 4, 'placeholder' => 'Guide biography (min 10 characters)...'],
            ])
            ->add('photoFile', FileType::class, [
                'label'    => 'Profile photo',
                'mapped'   => false,
                'required' => false,
                'attr'     => ['accept' => 'image/jpeg,image/png,image/webp'],
                'constraints' => [
                    new Assert\File(
                        maxSize: '2M',
                        mimeTypes: ['image/jpeg', 'image/png', 'image/webp'],
                        mimeTypesMessage: 'Upload a valid image (JPG, PNG, WEBP).'
                    ),
                ],
            ]);
    }

    public function configureOptions(OptionsResolver $resolver): void
    {
        $resolver->setDefaults([
            'data_class' => Guide::class,
            'is_new'     => true,
        ]);
    }
}