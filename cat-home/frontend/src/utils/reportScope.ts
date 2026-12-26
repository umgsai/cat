export function selectedGroup(params: URLSearchParams, defaultGroup?: string) {
  const action = params.get('op')
  if (action === 'groupReport' || action === 'historyGroupReport') {
    return params.get('group') || defaultGroup || ''
  }
  return ''
}

export function reportScope(history: boolean, group: string, graph = false) {
  const params = new URLSearchParams()
  if (group) {
    params.set('group', group)
  }
  const listAction = history ? 'history' : 'view'
  const groupAction = history ? 'historyGroupReport' : 'groupReport'
  const graphAction = history ? 'historyGraph' : 'graphs'
  const groupGraphAction = history ? 'historyGroupGraph' : 'groupGraphs'

  if (graph) {
    params.set('op', group ? groupGraphAction : graphAction)
  } else {
    params.set('op', group ? groupAction : listAction)
  }
  return params
}
