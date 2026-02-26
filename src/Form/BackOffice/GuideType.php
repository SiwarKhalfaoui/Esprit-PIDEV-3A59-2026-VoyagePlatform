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
        $isEdit = $options['is_edit'];

        $builder
            // ── Existing fields (unchanged) ───────────────────────────────────
            ->add('firstName', TextType::class, [
                'trim' => true,
                'attr' => ['maxlength' => 100, 'placeholder' => 'First name'],
            ])
            ->add('lastName', TextType::class, [
                'trim' => true,
                'attr' => ['maxlength' => 100, 'placeholder' => 'Last name'],
            ])
            ->add('bio', TextareaType::class, [
                'trim' => true,
                'attr' => ['maxlength' => 5000, 'rows' => 4, 'placeholder' => 'Guide biography'],
            ])
            ->add('languages', TextType::class, [
                'trim' => true,
                'attr' => ['maxlength' => 255, 'placeholder' => 'e.g. Arabic, French, English'],
            ])
            ->add('email', EmailType::class, [
                'trim' => true,
                'attr' => ['maxlength' => 150, 'placeholder' => 'email@example.com'],
            ])
            ->add('phone', TextType::class, [
                'trim' => true,
                'attr' => ['maxlength' => 30, 'placeholder' => '+216 12 345 678'],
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
            ])

            // ── New fields ────────────────────────────────────────────────────
            ->add('username', TextType::class, [
                'trim'     => true,
                'required' => true,
                'attr'     => [
                    'maxlength'    => 50,
                    'placeholder'  => 'Username (used to login)',
                    'autocomplete' => 'off',
                ],
                'constraints' => [
                    new Assert\NotBlank(message: 'Username is required.'),
                    new Assert\Length(min: 3, max: 50),
                ],
            ])
            ->add('plainPassword', PasswordType::class, [
                'label'    => 'Password',
                'mapped'   => false,
                'required' => !$isEdit,
                'attr'     => [
                    'placeholder'  => $isEdit
                        ? 'Leave blank to keep current password'
                        : 'Password (min 6 characters)',
                    'autocomplete' => 'new-password',
                ],
                'constraints' => $isEdit ? [] : [
                    new Assert\NotBlank(message: 'Password is required.'),
                    new Assert\Length(
                        min: 6,
                        max: 100,
                        minMessage: 'Password must be at least 6 characters.'
                    ),
                ],
            ])
            ->add('experienceYears', IntegerType::class, [
                'required' => false,
                'attr'     => [
                    'min'         => 0,
                    'placeholder' => 'Years of experience',
                ],
            ]);
    }

    public function configureOptions(OptionsResolver $resolver): void
    {
        $resolver->setDefaults([
            'data_class' => Guide::class,
            'is_edit'    => false,
        ]);
    }
}