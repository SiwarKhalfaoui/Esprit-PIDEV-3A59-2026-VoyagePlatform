<?php

namespace App\Form;

use App\Entity\Destination;
use Symfony\Component\Form\AbstractType;
use Symfony\Component\Form\FormBuilderInterface;
use Symfony\Component\OptionsResolver\OptionsResolver;

use Symfony\Component\Form\Extension\Core\Type\TextType;
use Symfony\Component\Form\Extension\Core\Type\TextareaType;
use Symfony\Component\Form\Extension\Core\Type\ChoiceType;

use Symfony\Component\Form\CallbackTransformer;
use Symfony\Component\Validator\Constraints as Assert;
use Vich\UploaderBundle\Form\Type\VichImageType;

use Symfony\Component\Intl\Countries;

class DestinationType extends AbstractType
{
    public function buildForm(FormBuilderInterface $builder, array $options): void
    {
        // Countries::getNames() => ["TN" => "Tunisia", "FR" => "France", ...]
        // ChoiceType expects => ["Tunisia" => "TN", ...]
        $countryChoices = array_flip(Countries::getNames());

        $builder
            ->add('name', TextType::class, [
                'label' => 'Name',
                'required' => true,
                'constraints' => [
                    new Assert\NotBlank(['message' => 'Name is required.']),
                    new Assert\Length([
                        'min' => 2,
                        'max' => 255,
                        'minMessage' => 'Name must be at least {{ limit }} characters.',
                        'maxMessage' => 'Name cannot be longer than {{ limit }} characters.',
                    ]),
                ],
                'attr' => [
                    'class' => 'form-control',
                    'placeholder' => 'Nom de la destination',
                ],
            ])

            // UI shows country list, value = ISO code
            ->add('country', ChoiceType::class, [
                'label' => 'Country',
                'required' => true,
                'placeholder' => 'Select a country',
                'choices' => $countryChoices,   // "Tunisia" => "TN"
                'constraints' => [
                    new Assert\NotBlank(['message' => 'Country is required.']),
                ],
                'attr' => [
                    'class' => 'form-control select2-country',
                ],
            ])

            ->add('description', TextareaType::class, [
                'label' => 'Description',
                'required' => false,
                'constraints' => [
                    new Assert\Length([
                        'max' => 2000,
                        'maxMessage' => 'Description cannot be longer than {{ limit }} characters.',
                    ]),
                ],
                'attr' => [
                    'class' => 'form-control',
                    'rows' => 4,
                    'placeholder' => 'Description de la destination',
                ],
            ])

            ->add('imageFile', VichImageType::class, [
                'label' => 'Destination Image',
                'required' => false,
                'allow_delete' => false,
                'download_uri' => false,
                'image_uri' => true,
                'constraints' => [
                    new Assert\File([
                        'maxSize' => '5M',
                        'mimeTypes' => ['image/jpeg', 'image/png', 'image/webp'],
                        'mimeTypesMessage' => 'Please upload a valid image (JPG, PNG, WEBP).',
                    ]),
                ],
                'attr' => [
                    'class' => 'form-control',
                ],
            ]);

        // ✅ Transform ISO <-> Country Name so DB stores NAME
        $builder->get('country')->addModelTransformer(new CallbackTransformer(
            // Entity -> Form (DB has "Tunisia" => form needs "TN")
            function ($countryName) {
                if (!$countryName) {
                    return null;
                }

                $names = Countries::getNames(); // ["TN" => "Tunisia", ...]
                $iso = array_search($countryName, $names, true);

                return $iso ?: null;
            },
            // Form -> Entity (form has "TN" => DB should store "Tunisia")
            function ($countryIso) {
                if (!$countryIso) {
                    return null;
                }

                return Countries::getName($countryIso) ?? $countryIso;
            }
        ));
    }

    public function configureOptions(OptionsResolver $resolver): void
    {
        $resolver->setDefaults([
            'data_class' => Destination::class,
        ]);
    }
}