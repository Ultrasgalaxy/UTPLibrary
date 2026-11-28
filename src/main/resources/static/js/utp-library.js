const utpLibrary = (function () {

    function init() {
        initTooltips();
        initBookGrid();
        initAdminNav();
        initSolicitudForm();
        initPerfilTabs();
    }

    function initTooltips() {
        if (!window.bootstrap) {
            return;
        }
        const tooltipTriggerList = [].slice.call(document.querySelectorAll('[data-bs-toggle="tooltip"]'));
        tooltipTriggerList.forEach(function (el) {
            bootstrap.Tooltip.getOrCreateInstance(el);
        });
    }

    function initBookGrid() {
        const searchInput = document.getElementById('bookSearch');
        const categorySelect = document.getElementById('categoryFilter');
        const bookGrid = document.getElementById('bookGrid');
        const bookCount = document.getElementById('bookCount');
        const noResults = document.getElementById('noResults');

        if (!searchInput || !bookGrid) {
            return;
        }

        function applyFilters() {
            function normalize(value) {
                return (value || '').normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLowerCase().trim();
            }

            const term = normalize(searchInput.value);
            const category = normalize(categorySelect ? categorySelect.value : '');
            let visible = 0;

            const cards = bookGrid.querySelectorAll('.utp-book-card');
            cards.forEach(function (card) {
                const title = normalize(card.dataset.title);
                const author = normalize(card.dataset.author);
                const cardCategory = normalize(card.dataset.category);
                const matchesTerm = term === '' || title.includes(term) || author.includes(term);
                const matchesCategory = category === '' || cardCategory === category;

                const show = matchesTerm && matchesCategory;

                const column = card.closest('.col-md-6, .col-lg-4');
                if (column) {
                    column.style.display = show ? '' : 'none';
                }
                if (show) {
                    visible++;
                }
            });

            if (bookCount) {
                const total = cards.length;
                bookCount.textContent = (visible === total) ? total + ' libros' : visible + ' de ' + total + ' libros';
            }
            if (noResults) {
                noResults.classList.toggle('d-none', visible > 0);
            }
        }

        searchInput.addEventListener('input', applyFilters);
        if (categorySelect) {
            categorySelect.addEventListener('change', applyFilters);
        }
    }

    function initAdminNav() {
        const nav = document.getElementById('adminNav');
        if (!nav) {
            return;
        }

        function activateSection(section) {
            const link = nav.querySelector('[data-section="' + section + '"]');
            if (!link) {
                return;
            }
            nav.querySelectorAll('.nav-link').forEach(function (l) {
                l.classList.toggle('active', l === link);
            });
            document.querySelectorAll('.utp-admin-panel').forEach(function (panel) {
                panel.classList.toggle('show', panel.getAttribute('data-panel') === section);
            });
        }

        nav.querySelectorAll('[data-section]').forEach(function (link) {
            link.addEventListener('click', function (e) {
                e.preventDefault();
                const section = link.getAttribute('data-section');
                activateSection(section);
                history.replaceState(null, '', '#' + section);
            });
        });

        const inicial = (location.hash || '').replace('#', '');
        if (inicial) {
            activateSection(inicial);
        }
    }

    function initSolicitudForm() {
        const form = document.getElementById('solicitudForm');
        if (!form) {
            return;
        }

        const sedeSelect = document.getElementById('sede');
        const fechaSelect = document.getElementById('fechaRecogida');
        const horaSelect = document.getElementById('horaRecogida');
        const horarioSede = document.getElementById('horarioSede');
        const sinHorario = document.getElementById('sinHorario');
        const btnSolicitar = document.getElementById('btnSolicitar');
        const fechaDevolucion = document.getElementById('fechaDevolucion');
        const telefonoInput = document.getElementById('telefono');
        const pasoSede = document.getElementById('pasoSede');
        const pasoHorario = document.getElementById('pasoHorario');
        const pasoDatos = document.getElementById('pasoDatos');
        const diasPrestamo = parseInt(form.dataset.diasPrestamo || '0', 10);
        const diasMaximos = parseInt(form.dataset.diasMaximos || '7', 10);

        if (!sedeSelect || !fechaSelect || !horaSelect) {
            return;
        }

        const DIAS = ['Dom', 'Lun', 'Mar', 'Mié', 'Jue', 'Vie', 'Sáb'];

        function parseFecha(value) {
            if (!value) {
                return null;
            }
            const partes = value.split('-').map(Number);
            if (partes.length !== 3 || partes.some(isNaN)) {
                return null;
            }
            return new Date(partes[0], partes[1] - 1, partes[2]);
        }

        function formatoIso(fecha) {
            const dd = String(fecha.getDate()).padStart(2, '0');
            const mm = String(fecha.getMonth() + 1).padStart(2, '0');
            return fecha.getFullYear() + '-' + mm + '-' + dd;
        }

        function formatoEtiqueta(fecha) {
            const dd = String(fecha.getDate()).padStart(2, '0');
            const mm = String(fecha.getMonth() + 1).padStart(2, '0');
            return DIAS[fecha.getDay()] + ' ' + dd + '/' + mm + '/' + fecha.getFullYear();
        }

        function minutosDeHora(texto) {
            if (!texto) {
                return null;
            }
            const partes = texto.split(':').map(Number);
            if (partes.length !== 2 || partes.some(isNaN)) {
                return null;
            }
            return partes[0] * 60 + partes[1];
        }

        function esHoy(fecha) {
            const hoy = new Date();
            return fecha.getFullYear() === hoy.getFullYear()
                && fecha.getMonth() === hoy.getMonth()
                && fecha.getDate() === hoy.getDate();
        }

        function horarioDeSede(option, fecha) {
            if (!option) {
                return null;
            }
            const dia = fecha.getDay();
            let apertura;
            let cierre;
            if (dia === 0) {
                apertura = option.dataset.domingoApertura;
                cierre = option.dataset.domingoCierre;
            } else if (dia === 6) {
                apertura = option.dataset.sabadoApertura;
                cierre = option.dataset.sabadoCierre;
            } else {
                apertura = option.dataset.semanaApertura;
                cierre = option.dataset.semanaCierre;
            }
            const inicio = minutosDeHora(apertura);
            const fin = minutosDeHora(cierre);
            if (inicio === null || fin === null || fin <= inicio) {
                return null;
            }
            return {inicio: inicio, fin: fin};
        }

        function construirHorarios(option, fecha) {
            const horario = horarioDeSede(option, fecha);
            if (!horario) {
                return [];
            }

            const ahora = new Date();
            const limite = new Date(ahora.getTime() + 15 * 60 * 1000);
            const horarios = [];

            for (let minuto = horario.inicio; minuto <= horario.fin - 30; minuto += 30) {
                if (esHoy(fecha)) {
                    const slot = new Date(fecha.getFullYear(), fecha.getMonth(), fecha.getDate(),
                        Math.floor(minuto / 60), minuto % 60);
                    if (slot <= limite) {
                        continue;
                    }
                }
                const hh = String(Math.floor(minuto / 60)).padStart(2, '0');
                const mm = String(minuto % 60).padStart(2, '0');
                horarios.push(hh + ':' + mm);
            }
            return horarios;
        }

        function actualizarDevolucion(fecha) {
            if (!fechaDevolucion || !fecha || diasPrestamo <= 0) {
                return;
            }
            const devolucion = new Date(fecha.getFullYear(), fecha.getMonth(), fecha.getDate() + diasPrestamo);
            const dd = String(devolucion.getDate()).padStart(2, '0');
            const mm = String(devolucion.getMonth() + 1).padStart(2, '0');
            const yyyy = devolucion.getFullYear();
            fechaDevolucion.textContent = dd + '/' + mm + '/' + yyyy;
        }

        const modalConfirmar = document.getElementById('modalConfirmarReserva');
        const btnConfirmarAceptar = document.getElementById('btnConfirmarReservaAceptar');
        const btnDescargarComprobanteModal = document.getElementById('btnDescargarComprobanteModal');
        const modalSedeTitulo = document.getElementById('pasoSedeTitulo');

        if (pasoSede) {
            pasoSede.classList.remove('d-none');
        }

        function mostrarPaso(paso) {
            if (pasoSede) {
                pasoSede.classList.remove('d-none');
            }
            if (pasoHorario) {
                pasoHorario.classList.toggle('d-none', paso !== 'horario');
            }
            if (pasoDatos) {
                pasoDatos.classList.toggle('d-none', paso !== 'datos');
            }
            if (modalSedeTitulo) {
                modalSedeTitulo.classList.toggle('d-none', paso !== 'sede');
            }
        }

        function horarioSeleccionadoValido() {
            if (!fechaSelect.value || !horaSelect.value) {
                return false;
            }
            const horarios = construirHorarios(sedeSelect.options[sedeSelect.selectedIndex],
                    parseFecha(fechaSelect.value));
            return horarios.indexOf(horaSelect.value) !== -1;
        }

        function telefonoValido() {
            if (!telefonoInput) {
                return true;
            }
            return telefonoInput.value.replace(/\D/g, '').length >= 7;
        }

        function actualizarEstadoConfirmacion() {
            const horarioListo = horarioSeleccionadoValido();
            if (btnSolicitar) {
                btnSolicitar.disabled = !(horarioListo && telefonoValido());
            }
        }

        function mostrarSinHorario(visible) {
            if (sinHorario) {
                sinHorario.classList.toggle('d-none', !visible);
            }
            if (btnSolicitar && visible) {
                btnSolicitar.disabled = true;
            }
        }

        function limpiarHoras(mensaje) {
            horaSelect.innerHTML = '';
            const opcion = document.createElement('option');
            opcion.value = '';
            opcion.textContent = mensaje;
            horaSelect.appendChild(opcion);
            horaSelect.disabled = true;
        }

        function actualizarFechas() {
            const sedeOption = sedeSelect.options[sedeSelect.selectedIndex];
            const sede = sedeSelect.value;
            fechaSelect.innerHTML = '';
            limpiarHoras('Selecciona una fecha primero');
            mostrarSinHorario(false);

            if (!sede) {
                const opcion = document.createElement('option');
                opcion.value = '';
                opcion.textContent = 'Selecciona una sede primero';
                fechaSelect.appendChild(opcion);
                fechaSelect.disabled = true;
                if (horarioSede) {
                    horarioSede.textContent = 'Selecciona una sede para conocer su horario oficial de atención.';
                }
                mostrarPaso('sede');
                return;
            }

            if (horarioSede) {
                horarioSede.textContent = 'Horario oficial: ' + (sedeOption.dataset.horario || '');
            }

            const hoy = new Date();
            const opcionVacia = document.createElement('option');
            opcionVacia.value = '';
            opcionVacia.textContent = 'Selecciona una fecha';
            fechaSelect.appendChild(opcionVacia);

            let disponibles = 0;
            for (let i = 0; i <= diasMaximos; i++) {
                const fecha = new Date(hoy.getFullYear(), hoy.getMonth(), hoy.getDate() + i);
                if (construirHorarios(sedeOption, fecha).length === 0) {
                    continue;
                }
                const opcion = document.createElement('option');
                opcion.value = formatoIso(fecha);
                opcion.textContent = formatoEtiqueta(fecha);
                fechaSelect.appendChild(opcion);
                disponibles++;
            }

            fechaSelect.disabled = disponibles === 0;
            if (disponibles === 0) {
                const opcion = document.createElement('option');
                opcion.value = '';
                opcion.textContent = 'No hay fechas disponibles';
                fechaSelect.appendChild(opcion);
                mostrarSinHorario(true);
            }
            mostrarPaso('horario');
        }

        function actualizarHorarios() {
            const sedeOption = sedeSelect.options[sedeSelect.selectedIndex];
            const fecha = parseFecha(fechaSelect.value);
            horaSelect.innerHTML = '';

            if (!fecha) {
                limpiarHoras('Selecciona una fecha primero');
                mostrarPaso('horario');
                return;
            }

            const horarios = construirHorarios(sedeOption, fecha);
            const opcionVacia = document.createElement('option');
            opcionVacia.value = '';
            opcionVacia.textContent = 'Selecciona una hora';
            horaSelect.appendChild(opcionVacia);

            horarios.forEach(function (hora) {
                const opcion = document.createElement('option');
                opcion.value = hora;
                opcion.textContent = hora;
                horaSelect.appendChild(opcion);
            });

            horaSelect.disabled = horarios.length === 0;

            if (horarios.length === 0) {
                horaSelect.value = '';
                mostrarSinHorario(true);
                return;
            }

            mostrarPaso('horario');
            actualizarDevolucion(fecha);
            actualizarEstadoConfirmacion();
        }

        function onHoraChange() {
            const fecha = parseFecha(fechaSelect.value);
            const hora = horaSelect.value;
            if (fecha && hora) {
                const horarios = construirHorarios(sedeSelect.options[sedeSelect.selectedIndex], fecha);
                if (horarios.indexOf(hora) !== -1) {
                    mostrarPaso('datos');
                    actualizarDevolucion(fecha);
                    actualizarEstadoConfirmacion();
                }
            }
        }

        sedeSelect.addEventListener('change', function () {
            actualizarFechas();
            if (btnSolicitar) {
                btnSolicitar.disabled = true;
            }
        });
        fechaSelect.addEventListener('change', actualizarHorarios);
        horaSelect.addEventListener('change', onHoraChange);
        if (telefonoInput) {
            telefonoInput.addEventListener('input', actualizarEstadoConfirmacion);
        }

        if (btnSolicitar) {
            btnSolicitar.addEventListener('click', function (event) {
                event.preventDefault();
                if (window.bootstrap && modalConfirmar) {
                    bootstrap.Modal.getOrCreateInstance(modalConfirmar).show();
                }
            });
        }

        if (btnDescargarComprobanteModal && modalConfirmar) {
            btnDescargarComprobanteModal.addEventListener('click', function () {
                if (window.bootstrap) {
                    bootstrap.Modal.getOrCreateInstance(modalConfirmar).hide();
                }
                const campoCodigo = document.getElementById('solicitudCodigo');
                const codigo = campoCodigo ? (campoCodigo.value || '') : '';
                if (codigo) {
                    const enlace = document.createElement('a');
                    enlace.href = '/solicitudes/' + encodeURIComponent(codigo) + '/comprobante';
                    enlace.download = 'comprobante-' + codigo + '.pdf';
                    document.body.appendChild(enlace);
                    enlace.click();
                    document.body.removeChild(enlace);
                }
            });
        }

        if (btnConfirmarAceptar && modalConfirmar) {
            btnConfirmarAceptar.addEventListener('click', function () {
                if (window.bootstrap) {
                    const modalInstance = bootstrap.Modal.getOrCreateInstance(modalConfirmar);
                    modalInstance.hide();
                }
                const formElement = document.getElementById('solicitudForm');
                if (formElement) {
                    formElement.submit();
                }
            });
        }

        actualizarFechas();
    }

    function initPerfilTabs() {
        if (!window.bootstrap || !window.location.hash) {
            return;
        }
        const trigger = document.querySelector(
            '[data-bs-toggle="tab"][data-bs-target="' + window.location.hash + '"], '
            + '[data-bs-toggle="tab"][href="' + window.location.hash + '"]');
        if (trigger) {
            bootstrap.Tab.getOrCreateInstance(trigger).show();
        }
    }

    return {
        init: init
    };
})();

document.addEventListener('DOMContentLoaded', utpLibrary.init);
