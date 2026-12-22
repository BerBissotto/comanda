/* Detalhe da comanda: reimprime o recibo que a própria página já traz montado */
(function () {
  'use strict';

  document.addEventListener('click', function (e) {
    var botao = e.target.closest('[data-imprimir]');
    if (botao && window.UI) window.UI.imprimir(botao.dataset.imprimir);
  });
})();
