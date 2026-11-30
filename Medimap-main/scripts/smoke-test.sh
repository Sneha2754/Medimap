#!/bin/bash
# API smoke test. Usage: scripts/smoke-test.sh [http://localhost:8080/api]
# NOTE: it reserves 2 units and adds a throw-away medicine/account, so it modifies demo data (make reset wipes it).
B=${1:-http://localhost:8080/api}
J='content-type: application/json'
jq_() { node -pe "const j=JSON.parse(require('fs').readFileSync(0));$1"; }
login() { curl -s -X POST $B/auth/login -H "$J" -d "{\"email\":\"$1\",\"password\":\"$2\"}" | jq_ 'j.token'; }
T=$(login user@medimap.dev User@1234); TP=$(login pharmacy@medimap.dev Pharma@1234); TA=$(login admin@medimap.dev Admin@1234)
echo "tokens: ${T:0:12}.. ${TP:0:12}.. ${TA:0:12}.."
echo "--- bad login:"; curl -s -X POST $B/auth/login -H "$J" -d '{"email":"user@medimap.dev","password":"nope"}'; echo
echo "--- user stats:"; curl -s $B/user/stats -H "authorization: Bearer $T"; echo
echo "--- search paracetamol:"; curl -s "$B/medicines?q=paracetamol" -H "authorization: Bearer $T" | jq_ 'j.results.map(r=>r.name+" avail="+r.available+" price="+r.price).join("\n")'
echo "--- nearby:"; curl -s "$B/pharmacies/nearby" -H "authorization: Bearer $T" | jq_ 'j.count+" total\n"+j.results.slice(0,5).map(p=>p.name+" "+p.distanceKm+"km open="+p.isOpen).join("\n")'
echo "--- details:"; curl -s "$B/medicines/1" -H "authorization: Bearer $T" | jq_ 'j.medicine.name+" saved="+j.saved+" stockists="+j.stockists.length'
echo "--- role guard user->admin:"; curl -s $B/admin/stats -H "authorization: Bearer $T"; echo
echo "--- no token:"; curl -s $B/user/stats; echo
echo "--- pharmacy stats:"; curl -s $B/pharmacy/dashboard -H "authorization: Bearer $TP" | jq_ 'JSON.stringify(j.stats)+" "+j.inventory.slice(0,3).map(i=>i.name+":"+i.stock+":"+i.status)'
echo "--- admin stats:"; curl -s $B/admin/stats -H "authorization: Bearer $TA"; echo
echo "--- reserve:"; curl -s -X POST $B/medicines/1/reserve -H "authorization: Bearer $T" -H "$J" -d '{"pharmacyId":1,"quantity":2}'; echo
echo "--- add inventory:"; curl -s -X POST $B/pharmacy/inventory -H "authorization: Bearer $TP" -H "$J" -d '{"name":"Smoke Syrup '$RANDOM'","stock":10,"price":40}'; echo
echo "--- register pharmacy:"; curl -s -X POST $B/auth/register -H "$J" -d '{"name":"Test Owner","email":"smoke'$RANDOM'@example.com","password":"password1","isPharmacy":true,"pharmacyName":"Smoke Pharma"}' | head -c 150; echo
echo "--- weak pw:"; curl -s -X POST $B/auth/register -H "$J" -d '{"name":"Abc","email":"a@b.co","password":"123"}'; echo
