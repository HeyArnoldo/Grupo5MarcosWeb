(() => {
    const root = document.documentElement;
    const button = document.querySelector('[data-theme-toggle]');
    const storageKey = 'paway-theme';
    let theme = 'light';
    try { theme = localStorage.getItem(storageKey) === 'dark' ? 'dark' : 'light'; } catch (_) { /* Storage may be disabled. */ }

    function applyTheme(value) {
        theme = value;
        root.dataset.theme = theme;
        root.dataset.bsTheme = theme;
        if (!button) return;
        const dark = theme === 'dark';
        button.setAttribute('aria-pressed', String(dark));
        button.setAttribute('aria-label', dark ? 'Activar modo claro' : 'Activar modo oscuro');
        button.querySelector('i')?.classList.toggle('bi-moon-stars', !dark);
        button.querySelector('i')?.classList.toggle('bi-sun', dark);
        const label = button.querySelector('span');
        if (label) label.textContent = dark ? 'Modo claro' : 'Modo oscuro';
    }

    applyTheme(theme);
    button?.addEventListener('click', () => {
        applyTheme(theme === 'dark' ? 'light' : 'dark');
        try { localStorage.setItem(storageKey, theme); } catch (_) { /* Keep the current page theme. */ }
    });
})();

document.querySelectorAll('[data-destination-fields]').forEach((fields) => {
    const province = fields.querySelector('[data-province]');
    const district = fields.querySelector('[data-district]');
    const error = fields.querySelector('[data-destination-error]');
    const groups = Array.from(district.querySelectorAll('optgroup'));
    let controller;

    function setOptions(values, selected = '') {
        district.replaceChildren(new Option('Selecciona un distrito', ''));
        values.forEach((value) => district.add(new Option(value, value, false, value === selected)));
        district.disabled = values.length === 0;
    }

    const initial = groups.find((group) => group.dataset.province === province.value);
    setOptions(initial ? Array.from(initial.children).map((option) => option.value) : [], district.value);

    province.addEventListener('change', async () => {
        controller?.abort();
        controller = new AbortController();
        error.textContent = '';
        setOptions([]);
        if (!province.value) return;
        try {
            const response = await fetch(`${province.dataset.apiBase}${encodeURIComponent(province.value)}/distritos`, {
                signal: controller.signal,
                headers: { Accept: 'application/json' }
            });
            if (!response.ok) throw new Error('Destination lookup failed');
            setOptions(await response.json());
        } catch (failure) {
            if (failure.name === 'AbortError') return;
            const fallback = groups.find((group) => group.dataset.province === province.value);
            setOptions(fallback ? Array.from(fallback.children).map((option) => option.value) : []);
            error.textContent = 'No se pudo consultar la API. Puedes usar los distritos cargados con la página.';
        }
    });
});

document.querySelectorAll('form[data-confirm]').forEach((form) => {
    form.addEventListener('submit', (event) => {
        if (!window.confirm(form.dataset.confirm)) event.preventDefault();
    });
});

const reducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)');
if (window.AOS && !reducedMotion.matches) {
    document.querySelectorAll('.banner-content, .quick-actions, .section-heading, .info-card, .service-feature, .coverage-card, .page-heading').forEach((element, index) => {
        element.dataset.aos = 'fade-up';
        element.dataset.aosDelay = String((index % 3) * 50);
    });
    try {
        window.AOS.init({ duration: 650, easing: 'ease-out-cubic', once: true, offset: 35 });
        document.documentElement.classList.add('aos-ready');
    } catch {
        document.documentElement.classList.remove('aos-ready');
    }
}
reducedMotion.addEventListener('change', (event) => {
    if (event.matches) document.documentElement.classList.remove('aos-ready');
});
document.querySelector('[data-form-errors]')?.focus();
document.querySelectorAll('[data-print-receipt]').forEach((button) => button.addEventListener('click', () => window.print()));
const minor = document.querySelector('[data-minor]');
if (minor) {
    const updateGuardian = () => document.querySelectorAll('[data-guardian]').forEach((field) => { field.required = minor.checked; });
    minor.addEventListener('change', updateGuardian);
    updateGuardian();
}

const mapElement = document.querySelector('[data-tracking-map]');
if (mapElement && window.L) {
    const latitude = Number(mapElement.dataset.lat);
    const longitude = Number(mapElement.dataset.lng);
    if (Number.isFinite(latitude) && Number.isFinite(longitude)) {
        const map = window.L.map(mapElement, { scrollWheelZoom: false }).setView([latitude, longitude], 13);
        const tiles = window.L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
            maxZoom: 19,
            attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors'
        }).addTo(map);
        const popup = document.createElement('strong');
        popup.textContent = mapElement.dataset.label;
        const pin = window.L.divIcon({ className: 'paway-map-marker', html: '<span aria-hidden="true">📦</span>', iconSize: [42, 42], iconAnchor: [21, 42], popupAnchor: [0, -44] });
        window.L.marker([latitude, longitude], { icon: pin, title: mapElement.dataset.label, alt: 'Punto de referencia del envío' }).addTo(map).bindPopup(popup).openPopup();
        tiles.on('tileerror', () => { document.querySelector('[data-map-fallback]').hidden = false; });
        // A failed tile request keeps the external location link available.
        mapElement.addEventListener('focusin', () => mapElement.scrollIntoView({ block: 'nearest' }));
    }
}

// ---------------------------------------------------------------------------------------------
// Bootstrap components: tooltips, popovers, toasts, carousel, confirmation modal and
// client-side form validation (the server still validates every request).
// ---------------------------------------------------------------------------------------------
const bootstrapApi = window.bootstrap;

if (bootstrapApi) {
    document.querySelectorAll('[data-bs-toggle="tooltip"], [data-paway-tooltip]').forEach((element) => {
        bootstrapApi.Tooltip.getOrCreateInstance(element, { trigger: 'hover focus' });
    });
    document.querySelectorAll('[data-bs-toggle="popover"]').forEach((element) => {
        bootstrapApi.Popover.getOrCreateInstance(element);
    });
    document.querySelectorAll('[data-paway-toast]').forEach((element) => {
        bootstrapApi.Toast.getOrCreateInstance(element).show();
    });
    const carousel = document.getElementById('homeCarousel');
    if (carousel && window.matchMedia('(prefers-reduced-motion: reduce)').matches) {
        // No automatic motion for people who asked the system to reduce it.
        bootstrapApi.Carousel.getOrCreateInstance(carousel, { ride: false, interval: false }).pause();
    }
}

const confirmModal = document.getElementById('confirmModal');
if (confirmModal && bootstrapApi) {
    const title = confirmModal.querySelector('#confirmModalTitle');
    const message = confirmModal.querySelector('#confirmModalMessage');
    const accept = confirmModal.querySelector('#confirmModalAccept');
    let pendingForm = null;

    confirmModal.addEventListener('show.bs.modal', (event) => {
        const trigger = event.relatedTarget;
        pendingForm = trigger && trigger.dataset.confirmForm ? document.getElementById(trigger.dataset.confirmForm) : null;
        if (!pendingForm) {
            event.preventDefault();
            return;
        }
        if (!pendingForm.checkValidity()) {
            // Do not ask for confirmation of a form that would not be accepted.
            event.preventDefault();
            pendingForm.classList.add('was-validated');
            pendingForm.querySelector(':invalid')?.focus();
            return;
        }
        const select = trigger.dataset.confirmSelect ? document.getElementById(trigger.dataset.confirmSelect) : null;
        const choice = select && select.selectedOptions[0] ? select.selectedOptions[0].text : '';
        title.textContent = trigger.dataset.confirmTitle || 'Confirmar acción';
        message.textContent = (trigger.dataset.confirmMessage || '¿Deseas continuar?').replace('{value}', choice);
        accept.textContent = trigger.dataset.confirmLabel || 'Confirmar';
        accept.className = 'btn ' + (trigger.dataset.confirmVariant === 'danger' ? 'btn-danger' : 'btn-paway');
    });

    accept.addEventListener('click', () => {
        const form = pendingForm;
        pendingForm = null;
        bootstrapApi.Modal.getInstance(confirmModal)?.hide();
        if (form) form.requestSubmit();
    });
}

const validationMessages = {
    valueMissing: 'Este campo es obligatorio.',
    typeMismatch: 'Ingresa un valor con el formato correcto.',
    patternMismatch: 'Revisa el formato del campo.',
    tooShort: 'El valor es demasiado corto.',
    tooLong: 'El valor es demasiado largo.',
    rangeUnderflow: 'El valor es menor que el mínimo permitido.',
    rangeOverflow: 'El valor es mayor que el máximo permitido.',
    stepMismatch: 'Ingresa un valor válido.',
    badInput: 'Ingresa un valor válido.'
};

function describeValidity(control) {
    if (control.validity.customError) return control.validationMessage;
    const reason = Object.keys(validationMessages).find((key) => control.validity[key]);
    return reason ? validationMessages[reason] : '';
}

/** Fields without a hand-written .invalid-feedback get one generated from their validity state. */
function syncFeedback(control) {
    if (!control.willValidate || control.type === 'hidden') return;
    const parent = control.parentElement;
    if (!parent) return;
    let feedback = Array.from(parent.children).find((child) => child.classList.contains('invalid-feedback'));
    if (!feedback) {
        feedback = document.createElement('div');
        feedback.className = 'invalid-feedback';
        feedback.dataset.generated = '';
        control.insertAdjacentElement('afterend', feedback);
    }
    if ('generated' in feedback.dataset) feedback.textContent = describeValidity(control);
}

/**
 * Server-side errors (th:errorclass + th:errors) belong to the previous submission: once the user edits
 * the field, or the browser validates the form again, they are cleared so only one message is shown.
 */
function clearServerError(control) {
    if (!control.classList.contains('is-invalid')) return;
    control.classList.remove('is-invalid');
    Array.from(control.parentElement?.children ?? [])
        .filter((el) => el.classList.contains('text-danger'))
        .forEach((el) => { el.hidden = true; });
}

document.querySelectorAll('form.needs-validation').forEach((form) => {
    form.noValidate = true;
    form.addEventListener('input', (event) => clearServerError(event.target));
    form.addEventListener('change', (event) => clearServerError(event.target));
    const confirmation = form.querySelector('[data-match]');
    const syncMatch = () => {
        if (!confirmation) return;
        const original = form.querySelector(confirmation.dataset.match);
        confirmation.setCustomValidity(original && confirmation.value !== original.value ? 'Las contraseñas no coinciden.' : '');
    };
    const refresh = () => {
        syncMatch();
        form.querySelectorAll('input, select, textarea').forEach(syncFeedback);
    };
    form.addEventListener('input', () => {
        if (form.classList.contains('was-validated')) refresh(); else syncMatch();
    });
    form.addEventListener('submit', (event) => {
        form.querySelectorAll('.is-invalid').forEach(clearServerError);
        refresh();
        if (!form.checkValidity()) {
            event.preventDefault();
            event.stopPropagation();
            form.querySelector(':invalid')?.focus();
        }
        form.classList.add('was-validated');
    });
});
