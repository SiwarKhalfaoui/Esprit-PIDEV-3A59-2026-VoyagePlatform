<?php

namespace App\Service;

class WeatherService
{
    public function getWeather(string $city): ?array
    {
        $weathers = [
            'Paris' => ['temp' => 15, 'description' => 'Nuageux', 'icon' => '03d'],
            'Tunis' => ['temp' => 22, 'description' => 'Ensoleillé', 'icon' => '01d'],
            'Lyon' => ['temp' => 12, 'description' => 'Pluie légère', 'icon' => '10d'],
            'Marseille' => ['temp' => 18, 'description' => 'Ciel dégagé', 'icon' => '01d'],
        ];
        return $weathers[$city] ?? ['temp' => 16, 'description' => 'Partiellement nuageux', 'icon' => '02d'];
    }
}
