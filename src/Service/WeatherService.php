<?php

namespace App\Service;

use Symfony\Component\DependencyInjection\Attribute\Autowire;
use Symfony\Contracts\HttpClient\HttpClientInterface;

class WeatherService
{
    private const API_URL = 'https://api.openweathermap.org/data/2.5/weather';

    /**
     * Put your real key in .env as WEATHER_API_KEY=xxxxx
     * and inject it via constructor.
     */
    private string $apiKey;

    public function __construct(
        private HttpClientInterface $httpClient,
        string $weatherApiKey = 'demo'
    ) {
        $this->apiKey = $weatherApiKey;
    }

    /**
     * Get weather for a city.
     *
     * @return array{temp: float, description: string, icon: string}|null
     */
    public function getWeather(string $city): ?array
    {
        $city = trim($city);
        if ($city === '') {
            return null;
        }

        // If no real key, return mock data (so the feature still works in dev)
        if ($this->apiKey === 'demo' || $this->apiKey === '') {
            return $this->getMockWeather($city);
        }

        try {
            $response = $this->httpClient->request('GET', self::API_URL, [
                'query' => [
                    'q' => $city,
                    'appid' => $this->apiKey,
                    'units' => 'metric',
                    'lang' => 'fr',
                ],
            ]);

            if ($response->getStatusCode() !== 200) {
                return $this->getMockWeather($city);
            }

            $data = $response->toArray(false);

            if (!isset($data['main']['temp'], $data['weather'][0]['description'], $data['weather'][0]['icon'])) {
                return $this->getMockWeather($city);
            }

            return [
                'temp' => (float) round((float) $data['main']['temp']),
                'description' => ucfirst((string) $data['weather'][0]['description']),
                'icon' => (string) $data['weather'][0]['icon'],
            ];
        } catch (\Throwable $e) {
            // any error => fallback to mock
            return $this->getMockWeather($city);
        }
    }

    /**
     * Mock weather data for dev/demo
     *
     * @return array{temp: float, description: string, icon: string}
     */
    private function getMockWeather(string $city): array
    {
        $weathers = [
            'Paris' => ['temp' => 15, 'description' => 'Nuageux', 'icon' => '03d'],
            'Tunis' => ['temp' => 22, 'description' => 'Ensoleillé', 'icon' => '01d'],
            'Lyon' => ['temp' => 12, 'description' => 'Pluie légère', 'icon' => '10d'],
            'Marseille' => ['temp' => 18, 'description' => 'Ciel dégagé', 'icon' => '01d'],
            'default' => ['temp' => 16, 'description' => 'Partiellement nuageux', 'icon' => '02d'],
        ];

        return $weathers[$city] ?? ['temp' => 16, 'feelsLike' => 14, 'humidity' => 65, 'description' => 'Partiellement nuageux', 'icon' => '02d', 'windSpeed' => 15, 'city' => $city];
    }
}