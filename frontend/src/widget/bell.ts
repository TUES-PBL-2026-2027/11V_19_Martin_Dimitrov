import styles from './bell.css?inline'
import { createInbox, InboxError, type GetToken, type Message } from './inbox'

const CHECK_EVERY_MS = 5_000
const BELL = 'M12 2a6 6 0 0 0-6 6v4.5L4 16v1h16v-1l-2-3.5V8a6 6 0 0 0-6-6Zm-2.5 17a2.5 2.5 0 0 0 5 0Z'

const time = new Intl.DateTimeFormat('en-GB', { dateStyle: 'medium', timeStyle: 'short' })

export function createBell(notiflowUrl: string, getToken: GetToken) {
  const inbox = createInbox(notiflowUrl, getToken)
  const newLabels = new Map<string, HTMLElement>()

  const bell = document.createElement('notiflow-bell')
  const root = bell.attachShadow({ mode: 'open' })
  const list = element('ul')
  const note = element('p', { className: 'note', role: 'status' })
  const panel = element('div', { className: 'panel', popover: 'auto', role: 'dialog', ariaLabel: 'Notifications' }, [
    element('h2', { textContent: 'Notifications' }),
    note,
    list,
  ])
  const badge = element('span', { className: 'badge', hidden: true })
  const button = element('button', { type: 'button', ariaLabel: 'Notifications', popoverTargetElement: panel }, [
    bellIcon(),
    badge,
  ])
  panel.addEventListener('beforetoggle', (event) => {
    const { bottom, right } = button.getBoundingClientRect()
    panel.style.setProperty('--top', `${bottom + 8}px`)
    panel.style.setProperty('--right', `${right}px`)
    if (event.newState === 'closed' && panel.contains(root.activeElement)) {
      button.focus()
    }
  })

  function show(messages: Message[]) {
    for (const message of messages.toReversed()) {
      const label = newLabels.get(message.id) ?? add(message)
      // An answer from before the message was read must not make it new again.
      label.hidden ||= message.readAt !== null
    }
    const unread = [...newLabels.values()].filter((label) => !label.hidden).length
    badge.hidden = unread === 0
    badge.textContent = unread > 9 ? '9+' : String(unread)
    button.ariaLabel = unread === 0 ? 'Notifications' : `Notifications, ${badge.textContent} unread`
  }

  function add(message: Message) {
    const label = element('span', { className: 'new', textContent: 'New' })
    const details = element('details', {}, [
      element('summary', {}, [
        element('span', { className: 'title', textContent: message.subject ?? message.body }),
        label,
        element('time', { dateTime: message.createdAt, textContent: time.format(new Date(message.createdAt)) }),
      ]),
      element('p', { textContent: message.body }),
    ])
    details.addEventListener('toggle', () => {
      if (details.open && !label.hidden) {
        void attempt(async () => show([await inbox.markRead(message.id)]))
      }
    })
    newLabels.set(message.id, label)
    list.prepend(element('li', {}, [details]))
    return label
  }

  async function attempt(action: () => Promise<void>) {
    let text: string
    try {
      await action()
      text = newLabels.size === 0 ? 'No messages yet.' : ''
    } catch (error) {
      text =
        error instanceof InboxError && error.status === 403
          ? 'This website is not allowed to show messages.'
          : 'Messages cannot be loaded right now.'
      if (note.textContent !== text) {
        console.warn('Notiflow bell:', error)
      }
    }
    if (note.textContent !== text) {
      note.textContent = text
    }
  }

  async function keepChecking() {
    await attempt(async () => show(await inbox.latest()))
    setTimeout(() => void keepChecking(), CHECK_EVERY_MS)
  }

  // Unlike a <style> element, this also works on websites with a strict Content-Security-Policy.
  const sheet = new CSSStyleSheet()
  sheet.replaceSync(styles)
  root.adoptedStyleSheets = [sheet]
  root.append(button, panel)
  void keepChecking()
  return bell
}

function element<K extends keyof HTMLElementTagNameMap>(
  tag: K,
  properties: Partial<HTMLElementTagNameMap[K]> = {},
  children: Node[] = [],
) {
  const created = Object.assign(document.createElement(tag), properties)
  created.append(...children)
  return created
}

function bellIcon() {
  const svg = document.createElementNS('http://www.w3.org/2000/svg', 'svg')
  svg.setAttribute('viewBox', '0 0 24 24')
  svg.setAttribute('aria-hidden', 'true')
  const path = document.createElementNS('http://www.w3.org/2000/svg', 'path')
  path.setAttribute('d', BELL)
  svg.append(path)
  return svg
}
