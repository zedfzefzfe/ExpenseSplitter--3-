# Install Prerequisites for Expense Sharing App
# This script uses Windows Package Manager (winget) to install Java and Maven

Write-Host "Installing Adoptium Temurin JDK 17..."
winget install -e --id EclipseAdoptium.Temurin.17

Write-Host "Installing Apache Maven..."
winget install -e --id Apache.Maven

Write-Host "Installing MySQL Server..."
winget install -e --id Oracle.MySQL

Write-Host "Installation commands sent. Please follow any on-screen prompts."
Write-Host "IMPORTANT: You may need to restart your terminal for changes to take effect."
