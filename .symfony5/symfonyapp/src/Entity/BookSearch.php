<?php

namespace App\Entity;

use App\Repository\BookSearchRepository;
use Doctrine\ORM\Mapping as ORM;

#[ORM\Entity(repositoryClass: BookSearchRepository::class)]
class BookSearch
{
    #[ORM\Id]
    #[ORM\GeneratedValue]
    #[ORM\Column]
    private ?int $id = null;

    public function getId(): ?int
    {
        return $this->id;
    }
    private $book; 
 public function getBook(): ?Book 
 { 
    return $this->book; 
 } 
 public function setBook(?Book $book): self 
 { 
    $this->book = $book; 
    return $this; 
 } 
}
