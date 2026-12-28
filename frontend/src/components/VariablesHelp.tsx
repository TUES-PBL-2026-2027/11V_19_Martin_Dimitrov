import styles from './VariablesHelp.module.css'

export function VariablesHelp() {
  return (
    <section className={styles.help}>
      <h2>Variables</h2>
      <p>
        Write a name in double braces where the text changes from message to message. Your program sends the values with
        each request.
      </p>
      <dl className={styles.example}>
        <dt>Template</dt>
        <dd>
          Hello <code>{'{{name}}'}</code>, order <code>{'{{number}}'}</code> was shipped.
        </dd>
        <dt>Values</dt>
        <dd>
          <code>{'"variables": {"name": "Maria", "number": "1001"}'}</code>
        </dd>
        <dt>Message</dt>
        <dd>Hello Maria, order 1001 was shipped.</dd>
      </dl>
      <p>
        Names can have letters, digits, dots, hyphens and underscores. If a value is missing, the request is rejected and
        nothing is sent.
      </p>
    </section>
  )
}
