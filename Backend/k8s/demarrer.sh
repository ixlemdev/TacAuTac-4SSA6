#!/bin/bash
# Lance toute l'application dans un cluster Kubernetes (k3s) qui tient dans un seul conteneur Docker.
# Depuis Backend :   ./k8s/demarrer.sh
# Les images doivent exister : docker compose build
set -e
cd "$(dirname "$0")/.."

echo "1. Arreter la version Docker Compose : elle utilise les memes ports (ses donnees sont gardees)"
docker compose --profile "*" stop

echo "2. Creer ou relancer le cluster"
docker start tacautac-k8s 2>/dev/null || docker run -d --name tacautac-k8s --hostname tacautac-k8s --privileged --tmpfs /run --tmpfs /var/run \
  -v tacautac-k8s:/var/lib/rancher/k3s \
  -p 127.0.0.1:6443:6443 -p 127.0.0.1:4200:4200 -p 127.0.0.1:8080:8080 \
  -p 127.0.0.1:8180:8180 -p 127.0.0.1:8761:8761 -p 127.0.0.1:8025:8025 \
  rancher/k3s:v1.36.1-k3s1 server --disable traefik
until docker exec tacautac-k8s kubectl get nodes 2>/dev/null | grep -q ' Ready'; do sleep 2; done
# le fichier qui permet a kubectl de parler a ce cluster (il contient une cle : jamais dans git)
docker exec tacautac-k8s sed 's/: default$/: tacautac/' /etc/rancher/k3s/k3s.yaml > k8s/kubeconfig.yaml
chmod 600 k8s/kubeconfig.yaml
export KUBECONFIG="$PWD/k8s/kubeconfig.yaml"
# Headlamp et kubectl lisent ~/.kube/config : on y met un lien vers ce fichier, sauf s'il existe deja
mkdir -p ~/.kube
if [ ! -e ~/.kube/config ]; then ln -sf "$KUBECONFIG" ~/.kube/config; fi

echo "3. Copier dans le cluster les images nouvelles ou modifiees"
deja_la=$(kubectl -n tacautac get deployments -o name 2>/dev/null || true)
a_relancer=""
copies=""
for image in $(kubectl kustomize . | awk '/image:/ {print $NF}' | sort -u); do
  docker image inspect "$image" >/dev/null 2>&1 || docker pull -q "$image"
  # la derniere version copiee est notee dans le volume du cluster
  numero=$(docker image inspect --format '{{.Id}}' "$image")
  note="/var/lib/rancher/k3s/copie-$(echo "$image" | tr '/:' '__')"
  if [ "$(docker exec tacautac-k8s cat "$note" 2>/dev/null)" = "$numero" ]; then continue; fi
  docker save "$image" | docker exec -i tacautac-k8s ctr -n k8s.io images import - >/dev/null
  copies="$copies $numero=$note"
  echo "   $image"
  service=$(basename "${image%:*}")
  if echo "$deja_la" | grep -q "/$service$"; then a_relancer="$a_relancer $service"; fi
done

echo "4. Lancer l'application"
kubectl apply -k .
# les images gardent le meme numero (1.0) : Kubernetes ne voit pas qu'elles ont change, on relance donc ces services un par un
for service in $a_relancer; do
  kubectl -n tacautac rollout restart deployment "$service"
  kubectl -n tacautac rollout status deployment "$service" --timeout=300s | tail -1
done
kubectl -n tacautac rollout status deployment --timeout=600s
# tout est lance : ces images ne seront plus recopiees tant qu'elles ne changent pas
for copie in $copies; do docker exec tacautac-k8s sh -c "echo ${copie%%=*} > ${copie#*=}"; done
kubectl -n tacautac get pods
echo
echo "Application : http://localhost:4200    Eureka : http://localhost:8761"
echo "Voir les pods : application Headlamp, cluster tacautac"
echo "Pour utiliser kubectl :   export KUBECONFIG=$KUBECONFIG"
echo "Arreter : docker stop tacautac-k8s     Tout effacer : docker rm -f tacautac-k8s && docker volume rm tacautac-k8s"
