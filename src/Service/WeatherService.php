<?php

namespace App\Service;

use Symfony\Component\DependencyInjection\Attribute\Autowire;
use Symfony\Contracts\HttpClient\HttpClientInterface;

class WeatherService
{
    private const API_URL = 'https://api.openweathermap.org/data/2.5/weather';

    public function __construct(
        private HttpClientInterface $httpClient,
        #[Autowire('%env(OPENWEATHER_API_KEY)%')]
        private string $apiKey
    ) {}

    /**
     * Get weather for a city. Falls back to mock if API key is not set.
     */
    public function getWeather(string $city): ?array
    {
        if ($this->apiKey === 'YOUR_OPENWEATHER_KEY_HERE' || empty($this->apiKey)) {
            return $this->getMockWeather($city);
        }

        try {
            $response = $this->httpClient->request('GET', self::API_URL, [
                'query' => [
                    'q'     => $city,
                    'appid' => $this->apiKey,
                    'units' => 'metric',
                    'lang'  => 'fr',
                ],
            ]);

            if ($response->getStatusCode() === 200) {
                $data = $response->toArray();
                return [
                    'temp'        => round($data['main']['temp']),
                    'feelsLike'   => round($data['main']['feels_like']),
                    'humidity'    => $data['main']['humidity'],
                    'description' => ucfirst($data['weather'][0]['description']),
                    'icon'        => $data['weather'][0]['icon'],
                    'windSpeed'   => round($data['wind']['speed'] * 3.6), // m/s → km/h
                    'city'        => $data['name'],
                ];
            }
        } catch (\Exception $e) {
            // Silently fall back to mock
        }

        return $this->getMockWeather($city);
    }

    private function getMockWeather(string $city): array
    {
        $weathers = [
            'Paris'     => ['temp' => 15, 'feelsLike' => 13, 'humidity' => 72, 'description' => 'Nuageux',           'icon' => '03d', 'windSpeed' => 18, 'city' => 'Paris'],
            'Tunis'     => ['temp' => 22, 'feelsLike' => 21, 'humidity' => 58, 'description' => 'Ensoleillé',        'icon' => '01d', 'windSpeed' => 12, 'city' => 'Tunis'],
            'Lyon'      => ['temp' => 12, 'feelsLike' => 10, 'humidity' => 80, 'description' => 'Pluie légère',      'icon' => '10d', 'windSpeed' => 22, 'city' => 'Lyon'],
            'Marseille' => ['temp' => 18, 'feelsLike' => 17, 'humidity' => 60, 'description' => 'Ciel dégagé',      'icon' => '01d', 'windSpeed' => 25, 'city' => 'Marseille'],
            'London'    => ['temp' => 10, 'feelsLike' => 7,  'humidity' => 85, 'description' => 'Couvert',           'icon' => '04d', 'windSpeed' => 30, 'city' => 'London'],
            'Madrid'    => ['temp' => 20, 'feelsLike' => 19, 'humidity' => 45, 'description' => 'Ensoleillé',        'icon' => '01d', 'windSpeed' => 15, 'city' => 'Madrid'],
        ];

        return $weathers[$city] ?? ['temp' => 16, 'feelsLike' => 14, 'humidity' => 65, 'description' => 'Partiellement nuageux', 'icon' => '02d', 'windSpeed' => 15, 'city' => $city];
    }
}