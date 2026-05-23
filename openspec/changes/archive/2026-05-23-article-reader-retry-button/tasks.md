## 1. ViewModel retry support

- [x] 1.1 `ArticleReaderViewModel.retry()` resets state to `Loading` and re-fetches
- [x] 1.2 A successful retry transitions state to `Success`

## 2. Error state UI

- [x] 2.1 Error state shows a "Retry" button (test tag `reader_retry`) that calls `viewModel.retry()`
- [x] 2.2 Error state shows an "Open in browser" button (test tag `reader_open_in_browser`) that opens the article URL
