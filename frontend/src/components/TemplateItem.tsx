import { useMutation, useQueryClient } from '@tanstack/react-query'
import { Link } from 'react-router'
import { notiflow, type Template } from '../api/notiflow'
import { templateQuery, templatesQuery } from '../api/queries'
import { allChannels } from './channels'
import { ChannelTag } from './ChannelTag'
import { ConfirmButton } from './ConfirmButton'
import { ErrorMessage } from './ErrorMessage'
import styles from './TemplateItem.module.css'

export function TemplateItem({ template }: { template: Template }) {
  const { id, name, isDefault, contents } = template
  const queryClient = useQueryClient()
  const onSuccess = () => {
    queryClient.removeQueries(templateQuery(id))
    return queryClient.invalidateQueries(templatesQuery)
  }
  const setDefault = useMutation({
    mutationFn: () => notiflow.updateTemplate(id, { name, contents, isDefault: true }),
    onSuccess,
  })
  const remove = useMutation({ mutationFn: () => notiflow.deleteTemplate(id), onSuccess })

  return (
    <li className={styles.item}>
      <div className={styles.summary}>
        <h2>
          <Link to={`/templates/${id}`}>{name}</Link>
        </h2>
        <p className={styles.channels}>
          {allChannels
            .filter((channel) => contents[channel])
            .map((channel) => (
              <ChannelTag key={channel} channel={channel} />
            ))}
        </p>
      </div>
      <div className={styles.actions}>
        {isDefault ? (
          <strong>Default</strong>
        ) : (
          <button type="button" disabled={setDefault.isPending} onClick={() => setDefault.mutate()}>
            Set as default
          </button>
        )}
        <ConfirmButton label="Delete" question={`Delete “${name}”?`} mutation={remove}>
          Requests that use this template will be rejected. Notifications that were already sent stay.
        </ConfirmButton>
      </div>
      <ErrorMessage error={setDefault.error} />
    </li>
  )
}
