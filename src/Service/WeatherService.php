<?php

namespace App\Service;

use Symfony\Contracts\HttpClient\HttpClientInterface;

/**
 * Service for fetching weather data from OpenWeatherMap API
 */
class WeatherService
{
    private const API_URL = 'https://api.openweathermap.org/data/2.5/weather';
    private const API_KEY = 'demo'; // Replace with actual key for production

    public function __construct(
        private HttpClientInterface $httpClient
    ) {}

    /**
     * Get weather for a city
     * @return array{temp: float, description: string, icon: string}|null
     */
    public function getWeather(string $city): ?array
    {
        try {
            // For demo purposes, return mock data
            // In production, uncomment the API call below
            return $this->getMockWeather($city);

            /*
            $response = $this->httpClient->request('GET', self::API_URL, [
                'query' => [
                    'q' => $city,
                    'appid' => self::API_KEY,
                    'units' => 'metric',
                    'lang' => 'fr'
                ]
            ]);

            if ($response->getStatusCode() === 200) {
                $data = $response->toArray();
                return [
                    'temp' => round($data['main']['temp']),
                    'description' => ucfirst($data['weather'][0]['description']),
                    'icon' => $data['weather'][0]['icon']
                ];
            }
            */
        } catch (\Exception $e) {
            return null;
        }

        return null;
    }

    /**
     * Mock weather data for demo
     */
    private function getMockWeather(string $city): array
    {
        $weathers = [
            'Paris' => ['temp' => 15, 'description' => 'Nuageux', 'icon' => '03d'],
            'Tunis' => ['temp' => 22, 'description' => 'Ensoleillé', 'icon' => '01d'],
            'Lyon' => ['temp' => 12, 'description' => 'Pluie légère', 'icon' => '10d'],
            'Marseille' => ['temp' => 18, 'description' => 'Ciel dégagé', 'icon' => '01d'],
            'default' => ['temp' => 16, 'description' => 'Partiellement nuageux', 'icon' => '02d']
        ];

        return $weathers[$city] ?? $weathers['default'];
    }
}
