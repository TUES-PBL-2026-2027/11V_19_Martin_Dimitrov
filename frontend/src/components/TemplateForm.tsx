import type { UseMutationResult } from '@tanstack/react-query'
import { useState } from 'react'
import type { Channel, Template, TemplateDraft } from '../api/notiflow'
import { allChannels, channelNames } from './channels'
import { Field, TextField } from './Field'
import { Form } from './Form'
import { Switch } from './Switch'
import styles from './TemplateForm.module.css'
import { VariablesHelp } from './VariablesHelp'

interface Props {
  template?: Template
  mutation: UseMutationResult<Template, Error, TemplateDraft>
}

export function TemplateForm({ template, mutation }: Props) {
  const [channels, setChannels] = useState<Channel[]>(() =>
    template ? allChannels.filter((channel) => template.contents[channel]) : ['EMAIL'],
  )

  const toggle = (channel: Channel) =>
    setChannels(channels.includes(channel) ? channels.filter((other) => other !== channel) : [...channels, channel])

  return (
    <div className={styles.page}>
      <VariablesHelp />
      <Form
        mutation={mutation}
        submitLabel="Save template"
        onSubmit={(values) => mutation.mutate(toDraft(values, channels))}
      >
        <Field label="Name" name="name" maxLength={100} defaultValue={template?.name} required />
        <label className={styles.default}>
          <input type="checkbox" name="isDefault" defaultChecked={template?.isDefault} />
          Use as the default template
        </label>
        {allChannels.map((channel) => {
          const isOn = channels.includes(channel)
          return (
            <section key={channel} className={styles.channel}>
              <h2>{channelNames[channel]}</h2>
              <Switch
                label={channelNames[channel]}
                checked={isOn}
                disabled={isOn && channels.length === 1}
                onChange={() => toggle(channel)}
              />
              <fieldset className={styles.content} disabled={!isOn} hidden={!isOn} aria-label={channelNames[channel]}>
                <ContentFields channel={channel} template={template} />
              </fieldset>
            </section>
          )
        })}
        <p className={styles.hint}>Turn on every channel that this template should support. It needs at least one.</p>
      </Form>
    </div>
  )
}

function ContentFields({ channel, template }: { channel: Channel; template?: Template }) {
  const content = template?.contents[channel]
  const hasSubject = channel === 'EMAIL' || channel === 'IN_APP'

  return (
    <>
      {hasSubject && (
        <Field
          label={channel === 'EMAIL' ? 'Subject' : 'Subject (optional)'}
          name={`contents[${channel}].subject`}
          maxLength={200}
          defaultValue={content?.subject ?? ''}
          required={channel === 'EMAIL'}
        />
      )}
      <TextField
        label="Text"
        name={`contents[${channel}].body`}
        rows={5}
        maxLength={10_000}
        defaultValue={content?.body}
        required
      />
    </>
  )
}

function toDraft(values: FormData, channels: Channel[]): TemplateDraft {
  return {
    name: String(values.get('name')),
    isDefault: values.has('isDefault'),
    contents: Object.fromEntries(
      channels.map((channel) => [
        channel,
        {
          subject: values.get(`contents[${channel}].subject`) || null,
          body: values.get(`contents[${channel}].body`),
        },
      ]),
    ),
  }
}
