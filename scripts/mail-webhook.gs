// Puente para que los mails de MovilidadMDQ (recuperar la contraseña, RF30)
// salgan desde la cuenta de Gmail de Ciro, sin contratar un servicio de mails.
// Copiado de tarjetas-nfc (panel-tarjetas/scripts/gmail-webhook.gs).
//
// Cómo se instala:
// 1. https://script.google.com/home → "Nuevo proyecto" (con la cuenta que manda los mails).
// 2. Pegar este código y poner el secreto real en la constante SECRET de abajo
//    (el mismo que va en Render como MAIL_WEBHOOK_SECRET). Ojo: se cambia la
//    constante, no este comentario.
// 3. Implementar → Nueva implementación → Aplicación web.
//    Ejecutar como: yo. Quién tiene acceso: cualquier persona.
// 4. Copiar la URL que termina en /exec y cargarla en Render como MAIL_WEBHOOK_URL.
const SECRET = 'REEMPLAZAR_SECRETO';
const FROM_NAME = 'MovilidadMDQ';

function doPost(e) {
  try {
    var data = JSON.parse(e.postData.contents);

    // Sin el secreto cualquiera que conozca la URL podría mandar mails a nombre de Ciro
    if (String(data.secret) !== SECRET) return ContentService.createTextOutput('no');
    if (!data.to || !data.subject) return ContentService.createTextOutput('faltan datos');

    MailApp.sendEmail(data.to, data.subject, data.text || '', { name: FROM_NAME });

    return ContentService.createTextOutput('ok');
  } catch (err) {
    return ContentService.createTextOutput('error: ' + err);
  }
}
