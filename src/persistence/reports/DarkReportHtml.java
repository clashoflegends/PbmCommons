package persistence.reports;

/** Inline presentation and section controls. No external scripts, fonts or CSS. */
final class DarkReportHtml {
    private DarkReportHtml() { }

    static final String HEADER = """
            <!doctype html>
            <html><head>
            <meta charset="UTF-8">
            <meta name="viewport" content="width=device-width, initial-scale=1">
            <meta name="color-scheme" content="dark">
            <title>Clash of Legends</title>
            <style>
            :root { color-scheme: dark; }
            * { box-sizing: border-box; }
            body { margin: 0; background: #171b21; color: #e3e8ef;
                   font: 15px/1.6 system-ui, -apple-system, "Segoe UI", sans-serif; }
            main { max-width: 1600px; margin: auto; padding: 24px 32px;
                   overflow-wrap: anywhere; }
            .report-text { white-space: pre-wrap; }
            h2 { margin: 24px 0 12px; padding: 12px 16px; background: #242c36;
                 border-left: 3px solid #b5cdea; color: #f1f5fa;
                 font-size: 1.15rem; line-height: 1.4; white-space: normal; }
            h2 div { text-align: left; }
            h2:has(button) { padding: 0; }
            h2 button { display: block; width: 100%; border: 0; padding: 12px 16px;
                        background: transparent; color: inherit; font: inherit;
                        font-weight: inherit; text-align: left; cursor: pointer; }
            h2 button::before { content: '\\25be'; display: inline-block; width: 1.25em; }
            h2 button[aria-expanded="false"]::before { content: '\\25b8'; }
            h2 button:hover { background: #303d4c; }
            h2 button:focus-visible { outline: 2px solid #9dcaff; outline-offset: 2px; }
            b { color: #f1f5fa; }
            a { color: #9dcaff; }
            a:visited { color: #c9b7ef; }
            a:focus-visible { outline: 2px solid #9dcaff; outline-offset: 3px; }
            hr { border: 0; border-top: 1px solid #465366; margin: 20px 0; }
            table { width: 100%; border-collapse: collapse; white-space: normal;
                    background: #1e252e; margin: 8px 0; font: inherit; }
            td { padding: 7px 10px; border-bottom: 1px solid #364253;
                 vertical-align: top; white-space: normal; }
            td[colspan] { background: #293544; }
            table table { margin: 0; }
            table table td { padding: 4px 6px; }
            pre { margin: 0; white-space: pre-wrap; overflow-wrap: anywhere;
                  font: 0.9em/1.6 ui-monospace, Consolas, monospace; }
            img { max-width: 100%; height: auto; }
            ::selection { background: #46668c; color: #fff; }
            @media (max-width: 700px) {
                main { padding: 12px; }
                td { padding: 5px; }
            }
            @media print {
                :root { color-scheme: light; }
                body, table, td[colspan], h2 { background: #fff; color: #111; }
                b, a, a:visited { color: #111; }
                main { max-width: none; padding: 0; }
                h2 { border-color: #555; break-after: avoid; }
                .report-section[hidden] { display: block !important; }
                h2 button::before { content: none; }
                h2 button:hover { background: transparent; }
                td, hr { border-color: #bbb; }
            }
            </style>
            </head><body><main>
            """;

    static final String FOOTER = """
            </main>
            <script>
            (() => {
                const report = document.querySelector('main');
                const headings = Array.from(report.children).filter(node => node.tagName === 'H2');
                headings.forEach((heading, index) => {
                    const nodes = [];
                    let next = heading.nextSibling;
                    while (next && next.nodeName !== 'H2') {
                        nodes.push(next);
                        next = next.nextSibling;
                    }
                    // Metadata headings with no body remain plain headings.
                    if (!nodes.some(node => node.nodeType === 1 || node.textContent.trim())) return;
                    const panel = document.createElement('div');
                    panel.className = 'report-section';
                    panel.id = 'report-section-' + index;
                    heading.after(panel);
                    nodes.forEach(node => panel.append(node));
                    const button = document.createElement('button');
                    button.type = 'button';
                    button.setAttribute('aria-expanded', 'true');
                    button.setAttribute('aria-controls', panel.id);
                    while (heading.firstChild) button.append(heading.firstChild);
                    heading.append(button);
                    button.addEventListener('click', () => {
                        panel.hidden = !panel.hidden;
                        button.setAttribute('aria-expanded', String(!panel.hidden));
                    });
                });
            })();
            </script>
            </body></html>
            """;
}
