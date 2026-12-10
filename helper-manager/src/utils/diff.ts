export interface DiffLine {
  type: 'add' | 'remove' | 'unchanged'
  content: string
  oldLine?: number
  newLine?: number
}

export interface DiffStats {
  added: number
  removed: number
  unchanged: number
}

/** 行级 diff（LCS），用于 AI 变更审查 */
export function computeLineDiff(oldText: string, newText: string): DiffLine[] {
  const oldLines = oldText.replace(/\r\n/g, '\n').split('\n')
  const newLines = newText.replace(/\r\n/g, '\n').split('\n')
  const m = oldLines.length
  const n = newLines.length
  const dp: number[][] = Array.from({ length: m + 1 }, () => Array(n + 1).fill(0))

  for (let i = 1; i <= m; i++) {
    for (let j = 1; j <= n; j++) {
      const row = dp[i]!
      if (oldLines[i - 1] === newLines[j - 1]) {
        row[j] = dp[i - 1]![j - 1]! + 1
      } else {
        row[j] = Math.max(dp[i - 1]![j]!, row[j - 1]!)
      }
    }
  }

  const ops: Array<{ type: 'add' | 'remove' | 'same'; oldIdx?: number; newIdx?: number }> = []
  let i = m
  let j = n
  while (i > 0 || j > 0) {
    if (i > 0 && j > 0 && oldLines[i - 1] === newLines[j - 1]) {
      ops.push({ type: 'same', oldIdx: i - 1, newIdx: j - 1 })
      i--
      j--
    } else if (j > 0 && (i === 0 || dp[i]![j - 1]! >= dp[i - 1]![j]!)) {
      ops.push({ type: 'add', newIdx: j - 1 })
      j--
    } else {
      ops.push({ type: 'remove', oldIdx: i - 1 })
      i--
    }
  }
  ops.reverse()

  const result: DiffLine[] = []
  let oldLine = 0
  let newLine = 0
  for (const op of ops) {
    if (op.type === 'same') {
      oldLine++
      newLine++
      result.push({
        type: 'unchanged',
        content: oldLines[op.oldIdx!] ?? '',
        oldLine,
        newLine,
      })
    } else if (op.type === 'remove') {
      oldLine++
      result.push({
        type: 'remove',
        content: oldLines[op.oldIdx!] ?? '',
        oldLine,
      })
    } else {
      newLine++
      result.push({
        type: 'add',
        content: newLines[op.newIdx!] ?? '',
        newLine,
      })
    }
  }
  return result
}

export function diffStats(lines: DiffLine[]): DiffStats {
  return {
    added: lines.filter(l => l.type === 'add').length,
    removed: lines.filter(l => l.type === 'remove').length,
    unchanged: lines.filter(l => l.type === 'unchanged').length,
  }
}
