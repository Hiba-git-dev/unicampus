(function () {
    var root = document.getElementById('classe-virtuelle');
    if (!root) return;
    var presents = document.getElementById('classe-presents');
    var count = document.getElementById('classe-count');
    var messages = document.getElementById('classe-messages');
    var statut = document.getElementById('classe-statut');
    var form = document.getElementById('classe-form');
    var input = document.getElementById('classe-input');
    var protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
    var url = protocol + '//' + window.location.host + root.dataset.contextPath
        + '/ws/classe/' + encodeURIComponent(root.dataset.seanceId);
    var socket = new WebSocket(url);

    socket.onopen = function () { statut.textContent = 'Connecté'; };
    socket.onclose = function () { statut.textContent = 'Déconnecté'; };
    socket.onmessage = function (event) {
        var data = JSON.parse(event.data);
        if (data.type === 'presence') {
            presents.textContent = '';
            count.textContent = data.presents.length;
            data.presents.forEach(function (nom) {
                var li = document.createElement('li');
                li.textContent = nom;
                presents.appendChild(li);
            });
        } else if (data.type === 'message') {
            var ligne = document.createElement('p');
            var auteur = document.createElement('strong');
            auteur.textContent = data.auteur + ' : ';
            ligne.appendChild(auteur);
            ligne.appendChild(document.createTextNode(data.texte));
            messages.appendChild(ligne);
            messages.scrollTop = messages.scrollHeight;
        }
    };
    form.addEventListener('submit', function (event) {
        event.preventDefault();
        if (socket.readyState === WebSocket.OPEN && input.value.trim()) {
            socket.send(input.value.trim());
            input.value = '';
        }
    });
})();
