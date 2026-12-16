import {money} from './api.js';

export const labels = {REQUESTED:'Demande reçue', SENT:'En attente de réponse', ACCEPTED:'Accepté',
  REJECTED:'Refusé', EXPIRED:'Expiré'};
export const date = value => new Date(value).toLocaleDateString('fr-FR');
export const validity = q => 'Valable jusqu’au ' + q.validUntil.split('-').reverse().join('/');

export async function quotePdf(q, shopName) {
  const [{default: pdf}, {default: fonts}] = await Promise.all([
    import('pdfmake/build/pdfmake.js'), import('pdfmake/build/vfs_fonts.js')
  ]);
  const amount = n => money(n, q.currency);
  const heading = ['Article', 'Qté', 'PU HT', 'PU net', 'Total HT'].map(text => ({text, bold:true, color:'#ffffff', fillColor:'#235648'}));
  const rows = q.lines.map((line, i) => [line.sku + '\n' + line.name, String(line.quantity),
    amount(q.offered[i].unitPrice), amount(line.unitPrice), amount(line.subtotal)]);
  return pdf.createPdf({
    defaultStyle:{fontSize:10, color:'#173831', lineHeight:1.35},
    content:[
      {text:shopName, bold:true, fontSize:14},
      {text:'Devis n° ' + q.id, fontSize:24, bold:true, margin:[0,15,0,4]},
      'Émis le ' + date(q.sentAt) + '   ·   ' + validity(q) + '   ·   ' + labels[q.status],
      {text:q.customerName, bold:true, margin:[0,18,0,0]}, q.customerEmail,
      {text:'Remise de ' + q.discount + ' % sur chaque prix unitaire HT', margin:[0,20,0,8]},
      {table:{headerRows:1, widths:['*',26,87,87,104], body:[heading,...rows]}, layout:'lightHorizontalLines'},
      {text:'Total HT   ' + amount(q.total), alignment:'right', bold:true, fontSize:15, margin:[0,16,0,0]},
      q.orderId ? 'Commande n° ' + q.orderId : ''
    ]
  }, undefined, undefined, fonts);
}
