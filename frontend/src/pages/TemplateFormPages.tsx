import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useNavigate, useParams } from 'react-router'
import { notiflow, type Template, type TemplateDraft } from '../api/notiflow'
import { templateQuery, templatesQuery } from '../api/queries'
import { QueryState } from '../components/QueryState'
import { TemplateForm } from '../components/TemplateForm'

export function NewTemplatePage() {
  const create = useSaveTemplate(notiflow.createTemplate)

  return (
    <>
      <h1>New template</h1>
      <TemplateForm mutation={create} />
    </>
  )
}

export function EditTemplatePage() {
  const { id = '' } = useParams()
  const template = useQuery(templateQuery(id))
  const update = useSaveTemplate((draft) => notiflow.updateTemplate(id, draft))

  return (
    <>
      <h1>Edit template</h1>
      {template.data ? (
        <TemplateForm key={id} template={template.data} mutation={update} />
      ) : (
        <QueryState query={template} />
      )}
    </>
  )
}

function useSaveTemplate(save: (draft: TemplateDraft) => Promise<Template>) {
  const queryClient = useQueryClient()
  const navigate = useNavigate()
  return useMutation({
    mutationFn: save,
    onSuccess: async (saved) => {
      queryClient.setQueryData(templateQuery(saved.id).queryKey, saved)
      await queryClient.invalidateQueries(templatesQuery)
      await navigate('/templates')
    },
  })
}
