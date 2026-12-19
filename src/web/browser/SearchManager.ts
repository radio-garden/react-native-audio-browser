import type { Track, SearchParams } from '../../types'
import type { BrowserManager } from './BrowserManager'

/**
 * Manages search functionality.
 * Resolves search queries using configured __search__ route.
 * Matches Android's search architecture.
 */
export class SearchManager {
  constructor(private browserManager: BrowserManager) {}

  /**
   * Executes a search query using the __search__ route configuration.
   * Matches Android's BrowserManager.search(params: SearchParams) behavior.
   *
   * @param params Search parameters (query is required, other fields optional)
   * @returns Array of matching tracks — empty only when the source found none
   * @throws The failure itself: an `Error` carrying a `NavigationErrorType`
   *   `code` from `HttpClient`, or `callback-error` when `searchCallback`,
   *   `searchConfig`, or the request transform fails or times out
   */
  async search(params: SearchParams): Promise<Track[]> {
    const results = (await this.browserManager.executeSearch(params)) ?? []

    // Transform artwork URLs on search results using async method with full Track access
    // Gated per track inside the resolver, as on Android — a result carrying a
    // plain `artwork` URL resolves even with no `artwork` config.
    return Promise.all(
      results.map(async (track) => {
        const artworkSource =
          await this.browserManager.resolveArtworkSource(track)
        if (artworkSource && !track.artworkSource) {
          return { ...track, artworkSource }
        }
        return track
      })
    )
  }
}
