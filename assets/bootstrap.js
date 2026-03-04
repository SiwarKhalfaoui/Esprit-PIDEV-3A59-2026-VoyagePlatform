import { startStimulusApp } from '@symfony/stimulus-bundle';

const app = startStimulusApp();
import { startStimulusApp } from '@symfony/stimulus-bundle';

const app = startStimulusApp();
// register any custom, 3rd party controllers here
// app.register('some_controller_name', SomeImportedController);
import './bootstrap.js';
import './styles/app.css';
import * as Turbo from '@hotwired/turbo';

Turbo.start();

console.log('This log comes from assets/app.js - welcome to AssetMapper! 🎉');