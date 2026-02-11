<?php

namespace App\Security;

use App\Entity\User;
use Doctrine\ORM\EntityManagerInterface;
use KnpU\OAuth2ClientBundle\Client\ClientRegistry;
use KnpU\OAuth2ClientBundle\Security\Authenticator\OAuth2Authenticator;
use Symfony\Component\HttpFoundation\RedirectResponse;
use Symfony\Component\HttpFoundation\Request;
use Symfony\Component\HttpFoundation\Response;
use Symfony\Component\PasswordHasher\Hasher\UserPasswordHasherInterface;
use Symfony\Component\Routing\RouterInterface;
use Symfony\Component\Security\Core\Authentication\Token\TokenInterface;
use Symfony\Component\Security\Core\Exception\AuthenticationException;
use Symfony\Component\Security\Http\Authenticator\Passport\Badge\UserBadge;
use Symfony\Component\Security\Http\Authenticator\Passport\Passport;
use Symfony\Component\Security\Http\Authenticator\Passport\SelfValidatingPassport;
use Symfony\Component\Security\Http\EntryPoint\AuthenticationEntryPointInterface;

class GoogleFacebookAuthenticator extends OAuth2Authenticator implements AuthenticationEntryPointInterface
{
    public function __construct(
        private ClientRegistry $clientRegistry,
        private EntityManagerInterface $entityManager,
        private RouterInterface $router,
        private UserPasswordHasherInterface $passwordHasher,
    ) {
    }

    public function supports(Request $request): ?bool
    {
        return $request->attributes->get('_route') === 'connect_google_check';
    }

    public function authenticate(Request $request): Passport
    {
        $clientKey = 'google';

        $client = $this->clientRegistry->getClient($clientKey);
        $accessToken = $this->fetchAccessToken($client);

        return new SelfValidatingPassport(
            new UserBadge($accessToken->getToken(), function () use ($accessToken, $client) {
                $oauthUser = $client->fetchUserFromToken($accessToken);

                $email = $oauthUser->getEmail();
                if (!$email) {
                    throw new AuthenticationException('Email non fourni par le fournisseur OAuth.');
                }

                $oauthId = (string) $oauthUser->getId();

                // 1. Utilisateur déjà connecté via Google ?
                $existingUser = $this->entityManager->getRepository(User::class)
                    ->findOneBy(['googleId' => $oauthId]);
                if ($existingUser) {
                    return $existingUser;
                }

                // 2. Utilisateur existant avec le même email ?
                $user = $this->entityManager->getRepository(User::class)
                    ->findOneBy(['email' => $email]);
                if ($user) {
                    $user->setGoogleId($oauthId);
                    $this->entityManager->flush();
                    return $user;
                }

                // 3. Créer un nouvel utilisateur
                $user = new User();
                $user->setEmail($email);
                $user->setNom($oauthUser->getLastName() ?? $oauthUser->getName() ?? '');
                $user->setPrenom($oauthUser->getFirstName() ?? $oauthUser->getName() ?? '');
                $user->setTel(null);
                $user->setGoogleId($oauthId);
                $user->setPassword($this->passwordHasher->hashPassword($user, bin2hex(random_bytes(32))));
                $user->setIsVerified(true);

                $this->entityManager->persist($user);
                $this->entityManager->flush();

                return $user;
            })
        );
    }

    public function onAuthenticationSuccess(Request $request, TokenInterface $token, string $firewallName): ?Response
    {
        $user = $token->getUser();
        if (in_array('ROLE_ADMIN', $user->getRoles())) {
            return new RedirectResponse($this->router->generate('app_user_dashboard'));
        }
        return new RedirectResponse($this->router->generate('app_home'));
    }

    public function onAuthenticationFailure(Request $request, AuthenticationException $exception): ?Response
    {
        $request->getSession()->getFlashBag()->add('error', $exception->getMessage());
        return new RedirectResponse($this->router->generate('app_login'));
    }

    public function start(Request $request, ?AuthenticationException $authException = null): Response
    {
        return new RedirectResponse($this->router->generate('app_login'), Response::HTTP_TEMPORARY_REDIRECT);
    }
}
