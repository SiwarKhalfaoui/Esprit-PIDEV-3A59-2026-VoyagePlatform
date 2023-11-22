<?php

namespace App\Controller\Admin;

use App\Entity\Borrowing;
use EasyCorp\Bundle\EasyAdminBundle\Controller\AbstractCrudController;
use EasyCorp\Bundle\EasyAdminBundle\Field\BooleanField;
use EasyCorp\Bundle\EasyAdminBundle\Field\IdField;
use EasyCorp\Bundle\EasyAdminBundle\Field\TextEditorField;
use EasyCorp\Bundle\EasyAdminBundle\Field\TextField;
use EasyCorp\Bundle\EasyAdminBundle\Field\DateTimeField;
use EasyCorp\Bundle\EasyAdminBundle\Config\Crud;
use EasyCorp\Bundle\EasyAdminBundle\Actions\Crud\IndexAction;
use EasyCorp\Bundle\EasyAdminBundle\Actions\Crud\DetailAction;
use EasyCorp\Bundle\EasyAdminBundle\Actions\Crud\EditAction;
use EasyCorp\Bundle\EasyAdminBundle\Actions\Crud\DeleteAction;
class BorrowingCrudController extends AbstractCrudController
{
    public static function getEntityFqcn(): string
    {
        return Borrowing::class;
    }

    
    public function configureFields(string $pageName): iterable
    {
        return [
            IdField::new('id'),
            TextField::new('Student'),
            TextEditorField::new('book'),
            //DateTimeField::new('dateBorrowed'),
        ];
    }
   

}
