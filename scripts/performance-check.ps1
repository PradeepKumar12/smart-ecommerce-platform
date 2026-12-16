param(
    [string]$Url = "http://localhost:8080/api/products/search?page=0&size=10",
    [ValidateRange(1, 10000)]
    [int]$Requests = 100
)

Add-Type -AssemblyName System.Net.Http

$client = New-Object System.Net.Http.HttpClient
$client.Timeout = [TimeSpan]::FromSeconds(15)
$durations = New-Object 'System.Collections.Generic.List[double]'
$total = [System.Diagnostics.Stopwatch]::StartNew()

try {
    for ($index = 0; $index -lt $Requests; $index++) {
        $requestTimer = [System.Diagnostics.Stopwatch]::StartNew()
        $response = $client.GetAsync(
            $Url,
            [System.Net.Http.HttpCompletionOption]::ResponseHeadersRead
        ).GetAwaiter().GetResult()

        try {
            if (-not $response.IsSuccessStatusCode) {
                throw "Request $($index + 1) returned HTTP $([int]$response.StatusCode)."
            }
            $null = $response.Content.ReadAsByteArrayAsync().GetAwaiter().GetResult()
        }
        finally {
            $requestTimer.Stop()
            $response.Dispose()
        }

        $durations.Add($requestTimer.Elapsed.TotalMilliseconds)
    }
}
finally {
    $total.Stop()
    $client.Dispose()
}

$sorted = @($durations | Sort-Object)
$p50Index = [Math]::Max(0, [Math]::Ceiling($Requests * 0.50) - 1)
$p95Index = [Math]::Max(0, [Math]::Ceiling($Requests * 0.95) - 1)
$average = ($durations | Measure-Object -Average).Average
$throughput = $Requests / $total.Elapsed.TotalSeconds

Write-Output ("URL: {0}" -f $Url)
Write-Output ("Requests: {0}" -f $Requests)
Write-Output ("Average: {0:N2} ms" -f $average)
Write-Output ("P50: {0:N2} ms" -f $sorted[$p50Index])
Write-Output ("P95: {0:N2} ms" -f $sorted[$p95Index])
Write-Output ("Throughput: {0:N2} requests/second" -f $throughput)
