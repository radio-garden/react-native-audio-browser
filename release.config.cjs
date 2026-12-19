const rules = [
  { type: 'feat', release: 'minor', title: 'Features' },
  { type: 'fix', release: 'patch', title: 'Bug Fixes' },
  { type: 'perf', release: 'patch', title: 'Performance Improvements' },
  { type: 'refactor', release: 'patch', title: 'Code Refactors' },
  { type: 'docs', release: 'patch', title: 'Documentation' },
  { type: 'chore', release: 'patch', title: 'Other changes' }
]

const sortMap = Object.fromEntries(
  rules.map((rule, index) => [rule.title, index])
)

/**
 * @type {import('semantic-release').GlobalConfig}
 */
module.exports = {
  branches: ['main', { name: 'next', prerelease: 'next' }],
  plugins: [
    [
      '@semantic-release/commit-analyzer',
      {
        preset: 'conventionalcommits',
        releaseRules: [
          { breaking: true, release: 'major' },
          { revert: true, release: 'patch' }
        ].concat(rules.map(({ type, release }) => ({ type, release })))
      }
    ],
    [
      '@semantic-release/release-notes-generator',
      {
        preset: 'conventionalcommits',
        presetConfig: {
          types: [
            { type: 'chore', scope: 'release', hidden: true },
            ...rules.map(({ type, title }) => ({
              type,
              section: title
            }))
          ]
        },
        writerOpts: {
          commitGroupsSort: (a, z) => sortMap[a.title] - sortMap[z.title]
        }
      }
    ],
    [
      '@semantic-release/changelog',
      {
        changelogFile: 'CHANGELOG.md'
      }
    ],
    '@semantic-release/npm',
    [
      '@semantic-release/github',
      {
        // The associated-PR lookup behind the comments crashes on a long range
        // (1134 commits): the release is out, but the run fails.
        successCommentCondition: false,
        // GitHub refuses a release body over 125,000 characters.
        releaseBodyTemplate:
          '<%= nextRelease.notes.length <= 125000 ? nextRelease.notes : "The notes are too long for a GitHub release: see [CHANGELOG.md](https://github.com/radio-garden/react-native-audio-browser/blob/" + nextRelease.gitTag + "/CHANGELOG.md)." %>'
      }
    ],
    [
      '@semantic-release/git',
      {
        assets: ['package.json', 'CHANGELOG.md'],
        // Without notes: a long release's notes overflow the command line (E2BIG).
        message: 'chore(release): ${nextRelease.version} [skip ci]'
      }
    ]
  ]
}
