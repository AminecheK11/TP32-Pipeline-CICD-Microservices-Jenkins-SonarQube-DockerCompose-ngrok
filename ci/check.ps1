$ErrorActionPreference = 'Stop'
foreach ($attempt in 1..48) {
    try {
        $registry = Invoke-RestMethod http://127.0.0.1:18761/eureka/apps -Headers @{Accept='application/json'} -TimeoutSec 5
        $names = $registry.applications.application.name
        if (@('GATEWAY','SERVICE-CAR','SERVICE-CLIENT') | Where-Object {$_ -notin $names}) { throw 'Enregistrement Eureka en cours' }
        $client = Invoke-RestMethod http://127.0.0.1:18081/api/client/1 -TimeoutSec 5
        $car = Invoke-RestMethod http://127.0.0.1:18082/api/car/1 -TimeoutSec 8
        $response = Invoke-RestMethod http://127.0.0.1:18888/SERVICE-CAR/api/car/1 -TimeoutSec 8
        if ($client.id -ne 1 -or $car.client.id -ne 1 -or $response.client.id -ne 1 -or $response.model -ne 'Clio') { throw 'Inconsistent response' }
        Write-Output "Eureka: $names"
        $response | ConvertTo-Json
        return
    } catch {
        if ($attempt -eq 48) { throw }
        Start-Sleep -Seconds 5
    }
}

