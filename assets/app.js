import './bootstrap.js';
import './styles/app.css';
import * as Turbo from '@hotwired/turbo';
import "@hotwired/turbo";

console.log('RESERVATION JS LOADED (admin)');

// ---------- Validators ----------
const validators = {
  trip: (value) => (!value ? "Veuillez choisir un voyage." : null),
  nbPersons: (value) => {
    if (value === undefined || value === null || value === '') return "Veuillez indiquer le nombre de personnes.";
    const n = Number(value);
    if (Number.isNaN(n)) return "Valeur invalide.";
    if (n < 1) return "Le nombre doit être supérieur à 0.";
    if (n > 10) return "Maximum 10 personnes.";
    return null;
  },
  paymentMethod: (value) => (!value ? "Veuillez choisir un mode de paiement." : null),
};

// ---------- Helpers ----------
const $ = (sel, ctx = document) => ctx.querySelector(sel);

const els = {
  form: $('#reservationForm'),
  submitBtn: $('#submitBtn'),
  summary: $('#formSummary'),
  summaryList: $('#summaryList'),
};

const state = {
  values: { trip:'', nbPersons:'', paymentMethod:'' },
  errors: { trip:null, nbPersons:null, paymentMethod:null }
};

function setFieldStatus(name, error){
  const field = document.querySelector(`.field[data-field="${name}"]`);
  if (!field) return;
  const input = field.querySelector('[data-field]');
  const errorBox = field.querySelector('.error');
  if (error){
    input?.classList.add('is-invalid');
    input?.classList.remove('is-valid');
    if (errorBox) errorBox.textContent = error;
  } else {
    input?.classList.remove('is-invalid');
    input?.classList.add('is-valid');
    if (errorBox) errorBox.textContent = '';
  }
}

function updateSummary(){
  if (!els.summary || !els.summaryList) return;
  const errors = Object.values(state.errors).filter(Boolean);
  if (errors.length === 0){
    els.summary.hidden = true;
    els.summaryList.innerHTML = '';
  } else {
    els.summary.hidden = false;
    els.summaryList.innerHTML = errors.map(m => `<li>${m}</li>`).join('');
  }
}

function computeFormValidity(){
  const hasErrors = Object.values(state.errors).some(Boolean);
  const filled =
    (state.values.trip ?? '') !== '' &&
    String(state.values.nbPersons ?? '').length > 0 &&
    (state.values.paymentMethod ?? '') !== '';
  const valid = !hasErrors && filled;
  if (els.submitBtn) els.submitBtn.disabled = !valid;
}

function validateField(name){
  const field = document.querySelector(`.field[data-field="${name}"]`);
  if (!field) return null;
  const input = field.querySelector('[data-field]');
  if (!input) return null;

  const value = input.tagName === 'SELECT' ? input.value : (input.value ?? '').trim();
  state.values[name] = value;

  const error = validators[name]?.(value) || null;
  state.errors[name] = error;

  setFieldStatus(name, error);
  updateSummary();
  computeFormValidity();
  return error;
}

function bindReservationForm(){
  if (!els.form){
    console.warn('reservationForm non trouvé sur cette page');
    return;
  }
  const fields = ['trip','nbPersons','paymentMethod'];

  fields.forEach(name => {
    const input = document.querySelector(`.field[data-field="${name}"] [data-field]`);
    if (!input) return;
    validateField(name);
    input.addEventListener('input', () => validateField(name));
    input.addEventListener('change', () => validateField(name));
    input.addEventListener('blur', () => validateField(name));
  });

  els.form.addEventListener('submit', (e) => {
    const results = ['trip','nbPersons','paymentMethod'].map(n => validateField(n));
    const hasErrors = results.some(Boolean);
    if (hasErrors){
      e.preventDefault();
      const firstInvalid = document.querySelector('.is-invalid');
      firstInvalid?.focus?.();
    }
  });
}

document.addEventListener('DOMContentLoaded', bindReservationForm);
 
