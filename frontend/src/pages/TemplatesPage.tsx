import { useQuery } from '@tanstack/react-query'
import { Link } from 'react-router'
import { templatesQuery } from '../api/queries'
import { PageTitle } from '../components/PageTitle'
import { QueryState } from '../components/QueryState'
import { TemplateItem } from '../components/TemplateItem'
import styles from './TemplatesPage.module.css'

export function TemplatesPage() {
  const templates = useQuery(templatesQuery)

  return (
    <>
      <div className={styles.heading}>
        <PageTitle>Templates</PageTitle>
        <Link to="/templates/new" className="button primary">
          New template
        </Link>
      </div>
      <p className={styles.intro}>
        A template is a saved text for one or more channels. The default template is used when a request names no
        template and has no message.
      </p>
      {!templates.data && <QueryState query={templates} />}
      {templates.data?.length === 0 && (
        <p className={styles.empty}>
          There are no templates yet. Create one so your programs only have to send values.
        </p>
      )}
      <ul className={styles.list}>
        {templates.data?.map((template) => (
          <TemplateItem key={template.id} template={template} />
        ))}
      </ul>
    </>
  )
}
