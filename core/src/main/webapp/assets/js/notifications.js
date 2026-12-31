(function () {
    var liste = document.getElementById('notifications-liste');
    if (!liste) return;
    var vide = document.getElementById('notifications-vide');
    var count = document.getElementById('notifications-count');
    var statut = document.getElementById('notifications-statut');
    var protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
    var socket = new WebSocket(protocol + '//' + window.location.host
        + liste.dataset.contextPath + '/ws/notifications');
    var nonLues = 0;

    socket.onopen = function () { statut.textContent = 'Connecté'; };
    socket.onclose = function () { statut.textContent = 'Déconnecté'; };
    socket.onmessage = function (event) {
        var data = JSON.parse(event.data);
        if (data.type !== 'notification') return;
        if (vide) vide.remove();
        var bloc = document.createElement('article');
        bloc.className = 'notification' + (data.lue ? '' : ' notification-non-lue');
        var titre = document.createElement('h2');
        titre.textContent = data.titre;
        var message = document.createElement('p');
        message.textContent = data.message;
        bloc.appendChild(titre);
        bloc.appendChild(message);
        if (data.lien && data.lien.charAt(0) === '/') {
            var lien = document.createElement('a');
            lien.href = liste.dataset.contextPath + data.lien;
            lien.textContent = 'Ouvrir';
            bloc.appendChild(lien);
        }
        if (!data.lue) {
            nonLues++;
            count.textContent = nonLues;
            var bouton = document.createElement('button');
            bouton.type = 'button';
            bouton.textContent = 'Marquer comme lue';
            bouton.addEventListener('click', function () {
                socket.send('lue:' + data.id);
                bloc.classList.remove('notification-non-lue');
                bouton.remove();
                nonLues--;
                count.textContent = nonLues;
            });
            bloc.appendChild(bouton);
        }
        liste.prepend(bloc);
    };
})();
