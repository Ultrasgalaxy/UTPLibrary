const utpLibrary = (function () {

    function init() {
        initTooltips();
        initBookGrid();
        initAdminNav();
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

    function bookAction(button) {
        const card = button.closest('.utp-book-card');
        const title = card ? card.dataset.title : 'Título';
        const modalTitle = document.getElementById('modalBookTitle');
        if (modalTitle) {
            modalTitle.textContent = title;
        }
        const modalEl = document.getElementById('bookModal');
        if (window.bootstrap && modalEl) {
            bootstrap.Modal.getOrCreateInstance(modalEl).show();
        }
    }

    return {
        init: init,
        bookAction: bookAction
    };
})();

document.addEventListener('DOMContentLoaded', utpLibrary.init);