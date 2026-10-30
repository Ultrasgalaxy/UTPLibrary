const utpLibrary = (function () {

    function init() {
        initTooltips();
        initBookGrid();
        initAdminNav();
        initSolicitudForm();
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

        nav.querySelectorAll('[data-section]').forEach(function (link) {
            link.addEventListener('click', function (e) {
                e.preventDefault();
                const section = link.getAttribute('data-section');

                nav.querySelectorAll('.nav-link').forEach(function (l) {
                    l.classList.toggle('active', l === link);
                });

                document.querySelectorAll('.utp-admin-panel').forEach(function (panel) {
                    panel.classList.toggle('show', panel.getAttribute('data-panel') === section);
                });
            });
        });
    }

    function initSolicitudForm() {
        const form = document.getElementById('solicitudForm');
        if (!form) {
            return;
        }

        const fechaInput = document.getElementById('fechaRecogida');
        const horaSelect = document.getElementById('horaRecogida');
        const sinHorario = document.getElementById('sinHorario');
        const btnSolicitar = document.getElementById('btnSolicitar');
        const fechaDevolucion = document.getElementById('fechaDevolucion');
        const diasPrestamo = parseInt(form.dataset.diasPrestamo || '0', 10);

        if (!fechaInput || !horaSelect) {
            return;
        }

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

        function esHoy(fecha) {
            const hoy = new Date();
            return fecha.getFullYear() === hoy.getFullYear()
                && fecha.getMonth() === hoy.getMonth()
                && fecha.getDate() === hoy.getDate();
        }

        function construirHorarios(fecha) {
            const dia = fecha.getDay();
            if (dia === 0) {
                return [];
            }

            const inicio = dia === 6 ? 9 * 60 : 8 * 60;
            const fin = dia === 6 ? 13 * 60 : 20 * 60;
            const ahora = new Date();
            const limite = new Date(ahora.getTime() + 15 * 60 * 1000);
            const horarios = [];

            for (let minuto = inicio; minuto <= fin - 30; minuto += 30) {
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

        function actualizarHorarios() {
            const fecha = parseFecha(fechaInput.value);
            horaSelect.innerHTML = '<option value="">Selecciona una hora</option>';

            if (!fecha) {
                if (sinHorario) {
                    sinHorario.classList.add('d-none');
                }
                return;
            }

            const horarios = construirHorarios(fecha);
            horarios.forEach(function (hora) {
                const opcion = document.createElement('option');
                opcion.value = hora;
                opcion.textContent = hora;
                horaSelect.appendChild(opcion);
            });

            const sinDisponibles = horarios.length === 0;
            if (sinHorario) {
                sinHorario.classList.toggle('d-none', !sinDisponibles);
            }
            if (btnSolicitar) {
                btnSolicitar.disabled = sinDisponibles;
            }
            actualizarDevolucion(fecha);
        }

        fechaInput.addEventListener('change', actualizarHorarios);
        actualizarHorarios();
    }

    return {
        init: init
    };
})();

document.addEventListener('DOMContentLoaded', utpLibrary.init);