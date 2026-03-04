import { startStimulusApp } from '@symfony/stimulus-bundle';

const app = startStimulusApp();
import { startStimulusApp } from '@symfony/stimulus-bundle';

const app = startStimulusApp();
// register any custom, 3rd party controllers here
// app.register('some_controller_name', SomeImportedController);

import * as Turbo from '@hotwired/turbo';
// Start Turbo but disable Drive (intercepting normal link clicks).
// This prevents Turbo from performing partial page visits when clicking
// nav links; links will perform full page loads instead.
Turbo.start();
if (Turbo && Turbo.session) {
	Turbo.session.drive = false;
}

console.log('assets/bootstrap.js: Stimulus and Turbo started');